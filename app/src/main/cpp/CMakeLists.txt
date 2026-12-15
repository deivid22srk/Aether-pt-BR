cmake_minimum_required(VERSION 3.22.1)
project(aether_gpu_helper)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_executable(aether-gpu-helper gpu_helper.cpp)
target_link_libraries(aether-gpu-helper vulkan log dl)

# Copia o executável para um caminho estável dentro do build, de onde o
# Gradle o empacota como asset (ver app/build.gradle.kts: copyGpuHelper).
add_custom_command(
    TARGET aether-gpu-helper
    POST_BUILD
    COMMAND ${CMAKE_COMMAND} -E copy_if_different
            $<TARGET_FILE:aether-gpu-helper>
            ${CMAKE_CURRENT_BINARY_DIR}/aether-gpu-helper
    COMMENT "Staging aether-gpu-helper for APK assets packaging"
)
