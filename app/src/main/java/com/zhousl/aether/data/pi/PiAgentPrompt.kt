package com.zhousl.aether.data.pi

import com.zhousl.aether.data.AppSettings
import com.zhousl.aether.data.LocalRuntimeId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DynamicPromptPlaceholderRegex = Regex("""\{\{\s*([A-Za-z0-9_-]+)\s*\}\}""")

internal fun buildPiAgentInstructions(
    settings: AppSettings,
    workspaceDirectory: String,
    runtimeId: LocalRuntimeId,
    agentModeEnabled: Boolean,
    chromeEnabled: Boolean = false,
): String = buildString {
    val configuredPrompt = expandDynamicPromptPlaceholders(settings.systemPrompt).trim()
    if (configuredPrompt.isNotBlank()) {
        append(configuredPrompt)
        append("\n\n")
    }
    append(
        "You are running inside Aether on Android. " +
            "The current local runtime is ${runtimeId.storageValue} and its session cwd is $workspaceDirectory. " +
            "Aether keeps Alpine and Termux workspaces independent when the runtime changes. " +
            "User-uploaded files are placed under uploads/; use read on the provided path when image or file contents are needed. " +
            "Aether-owned configuration, Skill, runtime, Extension, Phone Use, scheduled-task, and developer operations are exposed only through available aether_* tools. " +
            "Never modify LLM provider credentials or model configuration through self-management tools. " +
            "Only claim device actions or command results that were actually observed. " +
            "Android shared storage is mounted inside the runtime at /storage/emulated/0 (also linked at /sdcard) " +
            "when the user granted all-files access in Aether (Settings - MDG Games folder); the MDG games folder is " +
            "/storage/emulated/0/Download/mdg-emu-games/. List it directly with ls/read instead of saying it is unreachable; " +
            "only if /storage/emulated/0 really does not exist, ask the user to grant access there first. " +
            "IMAGES: when you create or generate an image the user should see, save it INSIDE the workspace directory " +
            "($workspaceDirectory) as PNG/JPG/WebP (convert PPM/BMP first, e.g. with Python/Pillow or ffmpeg) and embed it " +
            "in your reply with Markdown image syntax on its own line, e.g. ![short description]($workspaceDirectory/imagem.png). " +
            "Merely mentioning the filename in text does NOT display the image to the user. Remote http(s) images and " +
            "data:image/...;base64 URIs you produced can also be embedded the same way. " +
            "DISPLAY (Alpine): to actually present an image or GUI app on screen, use `aether-show <image>` or " +
            "`aether-show --run \"<gui command>\"` — it opens it on the virtual display :99 (Xvfb/Xvnc, no DRI3 needed), " +
            "captures the screen and prints the Markdown embed line for your reply. `aether-shot <path.png>` captures the " +
            "current :99 screen. There is no /dev/dri GPU render node on Android (that node is the display controller); " +
            "for GPU rendering use the Turnip/KGSL path already configured (TU_DEBUG=startkgsl; OpenGL clients run through " +
            "Zink with GALLIUM_DRIVER=zink), which works on the virtual display without DRI3. With --keep the app stays " +
            "open and is visible live in Aether's Chrome/noVNC screen when that session is running."
    )
    append(
        "\n\nGPU DRIVERS — DEFINITIONS MATTER: (1) 'System driver' means ONLY the proprietary Android Vulkan driver reached " +
            "by running `aether-gpu-system probe` (bionic helper using /system libvulkan + /vendor ICD, e.g. Adreno). " +
            "Alpine's own `vulkaninfo` (musl loader) only enumerates Mesa ICDs inside the rootfs — llvmpipe there is Mesa " +
            "software rendering and must NEVER be reported as the system driver. (2) Turnip (Mesa freedreno/KGSL, " +
            "TU_DEBUG=startkgsl) is the other real-GPU path. To compare drivers or claim which one a workload used, actually " +
            "run `aether-gpu-system probe` and quote its `selected=` line (must be a non-CPU device such as Adreno), and run " +
            "`vulkaninfo --summary` with the Turnip env for Turnip. If aether-gpu-system fails, report its exact error/exit " +
            "code instead of substituting Alpine vulkaninfo results."
    )
    if (agentModeEnabled) {
        append(
            "\n\nPhone Use is enabled for this chat. Use agent_display to operate Android via Accessibility. " +
                "The current mode is ${if (!settings.phoneUseVirtualDisplayEnabled) "foreground" else "Virtual Display (background)"}. " +
                "Input strategy: ${settings.phoneUseInputStrategy.storageValue}; output strategy: ${settings.phoneUseOutputStrategy.storageValue}. " +
                "observe/start and action results follow the input strategy. Element observations return a tree with temporary node_id values; screenshot observations return an image. " +
                "Prefer the configured output strategy. ${if (settings.phoneUseAllowStrategySwitch) "You may manually use the alternative when needed: tree/screenshot or input_strategy overrides observation for one action; node_id selects element actions, coordinates select gestures." else "Alternative strategy switching is disabled. Use only the configured observation and operation strategy."} " +
                "Node IDs are scoped to the latest observation, and the host revalidates the specific element before acting. Dynamic loading elsewhere does not invalidate an unchanged target. " +
                "Use visible, enabled, actionable elements. On element errors, action_succeeded=false: inspect the returned observation and choose a valid target. Avoid repeated observe/click loops; use an allowed real screenshot/gesture tool call if the target cannot be identified. " +
                "Never simulate USER/tool_result messages or write fictional tool outputs. Only actual agent_display results establish whether a device action succeeded. " +
                "Coordinate tap/swipe uses normalized 0..1000 coordinates: pixel_x / image_width * 1000, pixel_y / image_height * 1000. " +
                "Use text with an editable node_id; it replaces the field contents. Password values are redacted. " +
                "Foreground Phone Use changes the screen the user sees. Virtual Display global navigation is unavailable; use app elements. " +
                "When foreground phone work is complete, you may call agent_display with action=stop and return_to_aether=true to bring the user back to Aether for your final reply. " +
                "Leave return_to_aether omitted/false when the user should remain in the operated app to see or use the result. This choice is unavailable in Virtual Display mode."

        )
    }
    if (chromeEnabled) {
        append(
            "\n\nThe chat has enabled the browser tool (Chrome Extension tool). Prefer selectors and DOM-reading actions, and use coordinates only as a fallback."
        )
    }
}

private fun expandDynamicPromptPlaceholders(
    prompt: String,
    now: ZonedDateTime = ZonedDateTime.now(),
): String {
    if (!prompt.contains("{{")) return prompt
    val values = mapOf(
        "current_datetime" to now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        "current_date" to now.toLocalDate().toString(),
        "current_time" to now.toLocalTime().withNano(0).toString(),
        "timezone" to now.zone.id,
        "unix_timestamp" to now.toEpochSecond().toString(),
    )
    return DynamicPromptPlaceholderRegex.replace(prompt) { match ->
        values[match.groupValues[1].lowercase(Locale.US)] ?: match.value
    }
}
