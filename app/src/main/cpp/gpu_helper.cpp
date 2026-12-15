// aether-gpu-helper — usa a GPU real pelo DRIVER DO SISTEMA (Vulkan
// proprietário do Android, ex.: /vendor/lib64/hw/vulkan.adreno.so).
//
// Este binário é Android/bionic (NDK) e roda no processo Android, fora do
// rootfs musl do Alpine: é a única forma de um processo do Alpine alcançar o
// driver proprietário do sistema, porque bibliotecas bionic não carregam em
// processos musl. O Alpine apenas executa este helper (ver AlpineGpu.kt,
// que monta /system, /vendor e /opt/aether-gpu-helper no proot).
//
// Uso:
//   aether-gpu-helper probe                    -> enumera e imprime o device
//   aether-gpu-helper render <saida.ppm> [w h] -> limpa uma imagem na GPU,
//                                                 copia para host e grava PPM
//
// Saída: linhas CHAVE=valor no stdout (fáceis de interpretar pela IA).
// Exit codes: 0 ok | 2 nenhum device não-CPU | 3 Vulkan indisponível | 1 erro

#include <vulkan/vulkan.h>

#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <vector>

namespace {

const char* DeviceTypeName(VkPhysicalDeviceType type) {
    switch (type) {
        case VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU: return "DISCRETE_GPU";
        case VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU: return "INTEGRATED_GPU";
        case VK_PHYSICAL_DEVICE_TYPE_VIRTUAL_GPU: return "VIRTUAL_GPU";
        case VK_PHYSICAL_DEVICE_TYPE_CPU: return "CPU";
        default: return "UNKNOWN";
    }
}

uint32_t FindMemoryType(VkPhysicalDeviceMemoryProperties props, uint32_t typeBits,
                        VkMemoryPropertyFlags wanted) {
    for (uint32_t i = 0; i < props.memoryTypeCount; ++i) {
        if ((typeBits & (1u << i)) && (props.memoryTypes[i].propertyFlags & wanted) == wanted) {
            return i;
        }
    }
    return UINT32_MAX;
}

struct Context {
    VkInstance instance = VK_NULL_HANDLE;
    VkPhysicalDevice physical = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    VkQueue queue = VK_NULL_HANDLE;
    uint32_t queueFamily = UINT32_MAX;
    VkPhysicalDeviceProperties props{};
};

bool Init(Context& ctx) {
    VkApplicationInfo app{};
    app.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    app.pApplicationName = "aether-gpu-helper";
    app.applicationVersion = VK_MAKE_VERSION(1, 0, 0);
    app.apiVersion = VK_API_VERSION_1_0;

    VkInstanceCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    ci.pApplicationInfo = &app;
    if (vkCreateInstance(&ci, nullptr, &ctx.instance) != VK_SUCCESS) {
        std::fprintf(stderr, "vkCreateInstance falhou (libvulkan do sistema indisponível?)\n");
        return false;
    }

    uint32_t count = 0;
    vkEnumeratePhysicalDevices(ctx.instance, &count, nullptr);
    std::vector<VkPhysicalDevice> devices(count);
    vkEnumeratePhysicalDevices(ctx.instance, &count, devices.data());
    std::printf("device_count=%u\n", count);
    for (uint32_t i = 0; i < count; ++i) {
        VkPhysicalDeviceProperties p{};
        vkGetPhysicalDeviceProperties(devices[i], &p);
        std::printf("device_%u=%s|%s|api=%u.%u.%u|driver_version=%u|vendor=0x%04x\n", i,
                    p.deviceName, DeviceTypeName(p.deviceType),
                    VK_VERSION_MAJOR(p.apiVersion), VK_VERSION_MINOR(p.apiVersion),
                    VK_VERSION_PATCH(p.apiVersion), p.driverVersion, p.vendorID);
        if (ctx.physical == VK_NULL_HANDLE &&
            p.deviceType != VK_PHYSICAL_DEVICE_TYPE_CPU) {
            ctx.physical = devices[i];
            ctx.props = p;
        }
    }
    if (ctx.physical == VK_NULL_HANDLE) {
        std::fprintf(stderr, "nenhum device Vulkan não-CPU (driver do sistema ausente?)\n");
        std::printf("warning=no_non_cpu_vulkan_device_found\n");
        std::printf("hint=system loader enumerated only CPU/software devices; check /vendor ICD visibility\n");
        vkDestroyInstance(ctx.instance, nullptr);
        return false;
    }
    return true;
}

bool OpenDevice(Context& ctx) {
    uint32_t qCount = 0;
    vkGetPhysicalDeviceQueueFamilyProperties(ctx.physical, &qCount, nullptr);
    std::vector<VkQueueFamilyProperties> queues(qCount);
    vkGetPhysicalDeviceQueueFamilyProperties(ctx.physical, &qCount, queues.data());
    for (uint32_t i = 0; i < qCount; ++i) {
        if (queues[i].queueFlags & VK_QUEUE_GRAPHICS_BIT) {
            ctx.queueFamily = i;
            break;
        }
    }
    if (ctx.queueFamily == UINT32_MAX) return false;

    float priority = 1.0f;
    VkDeviceQueueCreateInfo qci{};
    qci.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    qci.queueFamilyIndex = ctx.queueFamily;
    qci.queueCount = 1;
    qci.pQueuePriorities = &priority;

    VkDeviceCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    ci.queueCreateInfoCount = 1;
    ci.pQueueCreateInfos = &qci;
    if (vkCreateDevice(ctx.physical, &ci, nullptr, &ctx.device) != VK_SUCCESS) return false;
    vkGetDeviceQueue(ctx.device, ctx.queueFamily, 0, &ctx.queue);
    return true;
}

void Shutdown(Context& ctx) {
    if (ctx.device) vkDestroyDevice(ctx.device, nullptr);
    if (ctx.instance) vkDestroyInstance(ctx.instance, nullptr);
}

// Renderiza "de verdade" na GPU: limpa uma imagem offscreen com a fila
// gráfica, copia para memória host e grava um PPM + estatísticas simples.
int Render(Context& ctx, const char* outPath, uint32_t width, uint32_t height) {
    VkDevice dev = ctx.device;
    VkPhysicalDeviceMemoryProperties memProps{};
    vkGetPhysicalDeviceMemoryProperties(ctx.physical, &memProps);

    VkImageCreateInfo ici{};
    ici.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    ici.imageType = VK_IMAGE_TYPE_2D;
    ici.format = VK_FORMAT_R8G8B8A8_UNORM;
    ici.extent = {width, height, 1};
    ici.mipLevels = 1;
    ici.arrayLayers = 1;
    ici.samples = VK_SAMPLE_COUNT_1_BIT;
    ici.tiling = VK_IMAGE_TILING_OPTIMAL;
    ici.usage = VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT;
    ici.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    VkImage image = VK_NULL_HANDLE;
    if (vkCreateImage(dev, &ici, nullptr, &image) != VK_SUCCESS) return 1;

    VkMemoryRequirements req{};
    vkGetImageMemoryRequirements(dev, image, &req);
    uint32_t memType = FindMemoryType(memProps, req.memoryTypeBits,
                                      VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
    VkMemoryAllocateInfo mai{};
    mai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    mai.allocationSize = req.size;
    mai.memoryTypeIndex = memType;
    VkDeviceMemory memory = VK_NULL_HANDLE;
    vkAllocateMemory(dev, &mai, nullptr, &memory);
    vkBindImageMemory(dev, image, memory, 0);

    const VkDeviceSize bufferSize = VkDeviceSize(width) * height * 4;
    VkBufferCreateInfo bci{};
    bci.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    bci.size = bufferSize;
    bci.usage = VK_BUFFER_USAGE_TRANSFER_DST_BIT | VK_BUFFER_USAGE_TRANSFER_SRC_BIT;
    bci.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    VkBuffer buffer = VK_NULL_HANDLE;
    vkCreateBuffer(dev, &bci, nullptr, &buffer);
    VkMemoryRequirements breq{};
    vkGetBufferMemoryRequirements(dev, buffer, &breq);
    uint32_t bMemType = FindMemoryType(
        memProps, breq.memoryTypeBits,
        VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
    VkMemoryAllocateInfo bmai{};
    bmai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    bmai.allocationSize = breq.size;
    bmai.memoryTypeIndex = bMemType;
    VkDeviceMemory bMemory = VK_NULL_HANDLE;
    vkAllocateMemory(dev, &bmai, nullptr, &bMemory);
    vkBindBufferMemory(dev, buffer, bMemory, 0);

    VkCommandPoolCreateInfo poolCi{};
    poolCi.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    poolCi.queueFamilyIndex = ctx.queueFamily;
    VkCommandPool pool = VK_NULL_HANDLE;
    vkCreateCommandPool(dev, &poolCi, nullptr, &pool);
    VkCommandBufferAllocateInfo cbai{};
    cbai.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    cbai.commandPool = pool;
    cbai.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    cbai.commandBufferCount = 1;
    VkCommandBuffer cmd = VK_NULL_HANDLE;
    vkAllocateCommandBuffers(dev, &cbai, &cmd);

    VkCommandBufferBeginInfo begin{};
    begin.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    vkBeginCommandBuffer(cmd, &begin);

    VkClearColorValue clear{};
    clear.float32[0] = 0.20f;
    clear.float32[1] = 0.60f;
    clear.float32[2] = 0.90f;
    clear.float32[3] = 1.00f;
    VkImageSubresourceRange range{VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
    vkCmdClearColorImage(cmd, image, VK_IMAGE_LAYOUT_GENERAL, &clear, 1, &range);

    VkBufferImageCopy region{};
    region.imageSubresource = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 0, 1};
    region.imageExtent = {width, height, 1};
    vkCmdCopyImageToBuffer(cmd, image, VK_IMAGE_LAYOUT_GENERAL, buffer, 1, &region);
    vkEndCommandBuffer(cmd);

    VkFenceCreateInfo fenceCi{VK_STRUCTURE_TYPE_FENCE_CREATE_INFO};
    VkFence fence = VK_NULL_HANDLE;
    vkCreateFence(dev, &fenceCi, nullptr, &fence);
    VkSubmitInfo submit{};
    submit.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submit.commandBufferCount = 1;
    submit.pCommandBuffers = &cmd;
    vkQueueSubmit(ctx.queue, 1, &submit, fence);
    vkWaitForFences(dev, 1, &fence, VK_TRUE, UINT64_MAX);

    void* data = nullptr;
    vkMapMemory(dev, bMemory, 0, bufferSize, 0, &data);
    const uint32_t* pixels = static_cast<const uint32_t*>(data);
    uint64_t checksum = 0;
    for (VkDeviceSize i = 0; i < bufferSize / 4; ++i) checksum += pixels[i];

    std::FILE* file = std::fopen(outPath, "wb");
    if (file) {
        std::fprintf(file, "P6\n%u %u\n255\n", width, height);
        const uint8_t* rgba = static_cast<const uint8_t*>(data);
        for (VkDeviceSize i = 0; i < bufferSize; i += 4) {
            std::fputc(rgba[i], file);
            std::fputc(rgba[i + 1], file);
            std::fputc(rgba[i + 2], file);
        }
        std::fclose(file);
    }
    std::printf("render_ok=1\nwidth=%u\nheight=%u\noutput=%s\nchecksum=%llu\n", width, height,
                outPath, static_cast<unsigned long long>(checksum));
    if (data) vkUnmapMemory(dev, bMemory);

    vkDestroyFence(dev, fence, nullptr);
    vkDestroyCommandPool(dev, pool, nullptr);
    vkDestroyBuffer(dev, buffer, nullptr);
    vkFreeMemory(dev, bMemory, nullptr);
    vkDestroyImage(dev, image, nullptr);
    vkFreeMemory(dev, memory, nullptr);
    return file ? 0 : 1;
}

}  // namespace

int main(int argc, char** argv) {
    const char* mode = argc > 1 ? argv[1] : "probe";
    Context ctx;
    if (!Init(ctx)) {
        std::printf("status=error\n");
        return 3;
    }
    std::printf("driver=system\n");
    std::printf("selected=%s|%s\n", ctx.props.deviceName, DeviceTypeName(ctx.props.deviceType));
    if (std::strcmp(mode, "render") == 0) {
        const char* out = argc > 2 ? argv[2] : "/tmp/aether-gpu-render.ppm";
        uint32_t w = argc > 3 ? static_cast<uint32_t>(std::atoi(argv[3])) : 800;
        uint32_t h = argc > 4 ? static_cast<uint32_t>(std::atoi(argv[4])) : 500;
        if (!OpenDevice(ctx)) {
            Shutdown(ctx);
            return 1;
        }
        int rc = Render(ctx, out, w, h);
        Shutdown(ctx);
        return rc;
    }
    Shutdown(ctx);
    return 0;
}
