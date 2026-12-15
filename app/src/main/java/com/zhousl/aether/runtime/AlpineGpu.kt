package com.zhousl.aether.runtime

import java.io.File

/**
 * GPU real (Adreno via KGSL) dentro do Alpine/proot.
 *
 * Por que o `vulkaninfo` tradicional só mostra llvmpipe: o Mesa stock do
 * Alpine enumera Vulkan pelo DRM (`/dev/dri`), mas em celulares Android a
 * GPU Adreno é exposta pelo kernel via KGSL (`/dev/kgsl-3d0`) — e montar
 * `/dev` no proot (o que o Aether já faz) não basta se o driver não foi
 * compilado com o backend KGSL.
 *
 * A correção usa a build "Mesa para contêineres Android" (lfdevs), feita
 * para proot/chroot com backend KGSL e publicada também para Alpine arm64:
 * o tarball traz apenas `libvulkan_freedreno.so` (Turnip) + o ICD JSON.
 * Instalamos esse overlay em `/opt/aether-turnip` no rootfs e apontamos o
 * loader Vulkan para ele com `VK_ICD_FILENAMES`, usando `TU_DEBUG=startkgsl`
 * para o Turnip falar com `/dev/kgsl-3d0` em vez de procurar DRM.
 *
 * Referências:
 * - https://github.com/lfdevs/mesa-for-android-container (Adreno 660: Vulkan OK)
 * - Mesa: `TU_DEBUG=startkgsl` seleciona o backend KGSL do driver freedreno/Turnip.
 */
object AlpineGpu {
    const val TURNIP_VERSION = "27.0.0-devel-20261129-r1"
    const val TURNIP_TARBALL_URL =
        "https://github.com/lfdevs/mesa-for-android-container/releases/download/" +
            "turnip-$TURNIP_VERSION/turnip_${TURNIP_VERSION}_alpine_3.24_arm64.tar.gz"

    /** Caminhos *dentro* do rootfs (guest). */
    const val GUEST_OVERLAY_DIR = "/opt/aether-turnip"
    const val GUEST_TURNIP_LIB = "$GUEST_OVERLAY_DIR/usr/lib/libvulkan_freedreno.so"
    const val GUEST_TURNIP_ICD =
        "$GUEST_OVERLAY_DIR/usr/share/vulkan/icd.d/freedreno_icd.aarch64.json"
    const val GUEST_ENV_SCRIPT = "/etc/profile.d/aether-gpu.sh"
    const val GUEST_INFO_COMMAND = "/usr/local/bin/aether-gpu-info"

    fun hostHasKgslDevice(): Boolean =
        File("/dev/kgsl-3d0").exists() || File("/dev/kgsl").exists()

    fun turnipLibHostFile(rootfsDir: File): File =
        File(rootfsDir, "opt/aether-turnip/usr/lib/libvulkan_freedreno.so")

    fun isTurnipInstalled(rootfsDir: File): Boolean = turnipLibHostFile(rootfsDir).isFile

    /**
     * Script executado *dentro* do Alpine (sh) uma única vez: instala loader
     * e ferramentas Vulkan do Alpine, baixa/descompacta o overlay Turnip,
     * reescreve o ICD para o caminho do overlay e cria o comando de diagnóstico.
     * Não usa `set -e` global: a falha de um pacote não deve impedir o restante.
     */
    fun installCommand(): String = """
        mkdir -p /opt/aether-turnip /usr/local/bin /etc/profile.d
        # Sem `apk add` aqui: esta instalação roda dentro de executeCommand e
        # disputaria o lock do banco do apk com a configuração/perfis do Alpine
        # ("Unable to lock database"). Os pacotes vulkan-loader/vulkan-tools/
        # mesa-vulkan-freedreno vêm pelo perfil "gpu" (serializado por mutex).
        TARBALL=/tmp/aether-turnip.tar.gz
        GDOWN=0
        if [ ! -f "${'$'}TARBALL" ]; then
          wget -q -O "${'$'}TARBALL" "$TURNIP_TARBALL_URL" && GDOWN=1
        fi
        if [ "${'$'}GDOWN" != "1" ] && command -v curl >/dev/null 2>&1; then
          curl -fsSL -o "${'$'}TARBALL" "$TURNIP_TARBALL_URL" && GDOWN=1
        fi
        if [ -f "${'$'}TARBALL" ]; then
          tar xzf "${'$'}TARBALL" -C /opt/aether-turnip
        fi
        ICD=/opt/aether-turnip/usr/share/vulkan/icd.d/freedreno_icd.aarch64.json
        if [ -f "${'$'}ICD" ]; then
          sed -i 's#"/usr/lib/libvulkan_freedreno.so"#"/opt/aether-turnip/usr/lib/libvulkan_freedreno.so"#' "${'$'}ICD"
        fi
        cat > /etc/profile.d/aether-gpu.sh <<'AETHER_GPU_EOF'
        export TU_DEBUG=startkgsl
        export VK_ICD_FILENAMES=/opt/aether-turnip/usr/share/vulkan/icd.d/freedreno_icd.aarch64.json
        export LD_LIBRARY_PATH=/opt/aether-turnip/usr/lib${'$'}{LD_LIBRARY_PATH:+:${'$'}LD_LIBRARY_PATH}
        AETHER_GPU_EOF
        cat > /usr/local/bin/aether-gpu-info <<'AETHER_GPU_EOF'
        #!/bin/sh
        echo "=== Aether GPU info ==="
        if [ -e /dev/kgsl-3d0 ]; then
          echo "kgsl: presente (/dev/kgsl-3d0)"
          [ -f /sys/class/kgsl/kgsl-3d0/gpu_model ] && echo "gpu_model: ${'$'}(cat /sys/class/kgsl/kgsl-3d0/gpu_model)"
          [ -f /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage ] && echo "gpu_busy%: ${'$'}(cat /sys/class/kgsl/kgsl-3d0/gpu_busy_percentage)"
        else
          echo "kgsl: AUSENTE (/dev/kgsl-3d0 nao existe neste dispositivo)"
        fi
        if [ -f /opt/aether-turnip/usr/lib/libvulkan_freedreno.so ]; then
          echo "turnip: overlay instalado ($TURNIP_VERSION)"
        else
          echo "turnip: overlay NAO instalado"
        fi
        echo "TU_DEBUG=${'$'}{TU_DEBUG:-} VK_ICD_FILENAMES=${'$'}{VK_ICD_FILENAMES:-}"
        echo "--- driver do sistema (aether-gpu-system probe) ---"
        if [ -x /usr/local/bin/aether-gpu-system ]; then
          /usr/local/bin/aether-gpu-system probe || true
        elif [ -x /opt/aether-gpu-helper/aether-gpu-helper ]; then
          env -u VK_ICD_FILENAMES -u TU_DEBUG -u LD_LIBRARY_PATH /opt/aether-gpu-helper/aether-gpu-helper probe || true
        else
          echo "helper do sistema nao disponivel (/opt/aether-gpu-helper)"
        fi
        if command -v vulkaninfo >/dev/null 2>&1; then
          vulkaninfo --summary 2>/dev/null | grep -E "deviceName|deviceType|driverID|driverName|driverInfo|apiVersion" || vulkaninfo --summary 2>&1 | head -40
        else
          echo "vulkaninfo: nao encontrado (apk add vulkan-tools vulkan-loader)"
        fi
        AETHER_GPU_EOF
        chmod +x /usr/local/bin/aether-gpu-info
        cat > /usr/local/bin/aether-gpu-system <<'AETHER_GPU_EOF'
        #!/bin/sh
        # GPU pelo DRIVER DO SISTEMA (proprietario, ex.: Adreno via
        # /vendor/lib64/hw/vulkan.adreno.so): executa o helper bionic do app,
        # montado em /opt/aether-gpu-helper pelo proot (com /system e /vendor).
        #
        # CRITICO: limpar o ambiente do guest antes de exec(bionic):
        # - VK_ICD_FILENAMES do Turnip (musl) faria o loader do sistema tentar
        #   carregar o ICD errado (ou nenhum) e o device viraria llvmpipe/nenhum;
        # - LD_LIBRARY_PATH do guest (libs musl) envenena o linker bionic;
        # - TU_DEBUG e especifico do Mesa/freedreno.
        unset VK_ICD_FILENAMES TU_DEBUG LD_LIBRARY_PATH
        BIN=/opt/aether-gpu-helper/aether-gpu-helper
        if [ -x "${'$'}BIN" ]; then
          if [ -x /system/bin/linker64 ]; then
            exec /system/bin/linker64 "${'$'}BIN" "${'$'}@"
          fi
          exec "${'$'}BIN" "${'$'}@"
        fi
        echo "aether-gpu-system: helper do sistema nao encontrado em /opt/aether-gpu-helper (bind do proot ausente?)" >&2
        exit 127
        AETHER_GPU_EOF
        chmod +x /usr/local/bin/aether-gpu-system
        ls -l /opt/aether-turnip/usr/lib/libvulkan_freedreno.so 2>/dev/null || echo "turnip lib nao encontrada apos instalacao"
    """.trimIndent()

    /** Variáveis de ambiente (guest) aplicadas quando o overlay está instalado e há KGSL. */
    fun guestEnvironment(rootfsDir: File): Map<String, String> {
        if (!hostHasKgslDevice() || !isTurnipInstalled(rootfsDir)) return emptyMap()
        return mapOf(
            "TU_DEBUG" to "startkgsl",
            "VK_ICD_FILENAMES" to GUEST_TURNIP_ICD,
            "AETHER_GPU" to "turnip-kgsl",
        )
    }
}
