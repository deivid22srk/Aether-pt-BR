<p align="center">
  <img src="app/src/main/res/drawable-nodpi/aether_mark.png" width="128" height="128" alt="Aether Logo">
</p>

<h1 align="center">Aether</h1>

<p align="center">
  <strong>Soar with local AI.</strong><br>
  A stunning, localized, highly extensible general-purpose AI Agent for Android, iOS and macOS.
</p>

<p align="center">
  <a href="README_zh.md">中文</a> •
  <a href="#-visuals--experience">Visuals & Experience</a> •
  <a href="#-high-extensibility">Extensions</a> •
  <a href="#-core-features">Core Features</a> •
  <a href="https://aether.baimoqilin.com/docs">Documentation</a>
</p>

<p align="center">
  <a href="https://apps.apple.com/app/id6793855391">
    <img alt="Download on the App Store" height="48" src="public/badge-appstore.svg" />
  </a>
  &nbsp;
  <a href="https://github.com/Zhou-Shilin/Aether/releases">
    <img alt="Get the APK on GitHub" height="48" src="public/badge-android.svg" />
  </a>
</p>

<p align="center">
  <table>
    <tr>
      <td><img src="public/welcome.jpg" width="280"></td>
      <td><img src="public/agentmode.jpg" width="280"></td>
      <td><img src="public/chat.jpg" width="280"></td>
      <td><img src="public/research.jpg" width="280"></td>
    </tr>
  </table>
</p>

---

## 🌪️ Aether 

> "When the great Peng bird journeys to the Southern Ocean, it flaps the water for three thousand miles, spiraling upward on a whirlwind (*Aether/Fuyao*) to ninety thousand miles, and travels for six months before resting."

**Aether** is dedicated to bringing a modern, local AI Agent experience to mobile and desktop devices (Android, iOS, and macOS). Built on top of the Pi framework, it pairs a minimalist, polished UI with immense extensibility, seamless tool calling, and full extension ecosystem support.

## 🧩 High Extensibility

Aether natively supports loading standard [Pi Extensions](https://github.com/earendil-works/pi). To bring TUI-oriented extensions seamlessly to mobile touchscreens, Aether provides a rich **Extension API** allowing extensions to inject custom settings cards, interactive composer widgets, overlay transcript viewers, prompt interceptors, and semantic tool titles.

| Extension | Description | Repository |
| :--- | :--- | :--- |
| **Pi Web Access*** | Web search across 20+ providers (OpenAI, Brave, Exa, Tavily, Perplexity, Gemini, SearXNG), GitHub repo cloning, PDF extraction, and YouTube/video understanding with native settings and transcript cards. | [AetherExtensions/pi-web-access](https://github.com/AetherExtensions/pi-web-access) |
| **Pi MCP Adapter*** | Model Context Protocol (MCP) gateway supporting Stdio, Streamable HTTP, SSE, and Unix domain sockets with lazy loading, token-saving tool discovery, interactive OAuth authentication, and a visual server management GUI. | [AetherExtensions/pi-mcp-adapter](https://github.com/AetherExtensions/pi-mcp-adapter) |
| **Pi Subagents*** | Claude Code-style autonomous sub-agents with parallel background execution, mid-run steering, live widget & FleetView cards above the composer, conversation overlay viewer, and `@handle` prompt mentions. | [AetherExtensions/pi-subagents](https://github.com/AetherExtensions/pi-subagents) |

*\* means it's an official extension adapted by the Aether team. Add your extension to the list by [submitting a PR](https://github.com/Zhou-Shilin/Aether/pulls).*

Extensions can be installed directly as zip packages in **Settings → Extensions → Import extension**.

For extension development documentation, see <https://aether.baimoqilin.com/docs/extensions/overview.md>.


## 📱 Visuals & Experience

Aether's UI and interactions are heavily inspired by excellent, mature applications like ChatGPT, Codex CLI/App, Gemini, and Poco Agent. Every animation and interaction detail has been carefully polished to break the stereotype that "open-source means cheap and unrefined."

<p align="center">
  <table>
    <tr>
      <td><img src="public/input_bar.jpg" width="280"></td>
      <td><img src="public/tool_execution.jpg" width="280"></td>
      <td><img src="public/msg_options.jpg" width="280"></td>
    </tr>
  </table>
</p>


## ✨ Core Features

- **Stunning UI & Silky Smooth Interactions**: Distilling the design essence of top-tier apps like ChatGPT to create a minimalist, modern, and elegant interface.
- **Pi Harness Kernel**: Powered by the Pi framework, providing the widest LLM provider compatibility and a lightweight, highly efficient Agent execution engine.
- **Extreme Extensibility**: Inherits Pi's complete extension model while providing Aether's proprietary Script Extensions and Native Mods system to deeply customize mobile UI, settings, composer widgets, and runtime behavior.
- **Built-in Alpine VM**: Includes an automatically installed Alpine Linux environment to run shell commands and tools out of the box.
- **System File Manager Access** (Android): After initializing Alpine, select **Aether (Alpine)** in the system Files app or SAF document picker's sidebar to browse the environment and `/workspace`, create, edit, rename, delete, or copy files between Alpine and device storage. Changes apply directly to the files used by proot. System mounts such as `/dev`, `/proc`, and `/sys` are excluded.
- **Extensible Host Control**: Supports optional Shizuku and Termux integration for direct device manipulation and automation. (Android only)


## 🚀 Quick Start

See <https://aether.baimoqilin.com/docs/quickstart>.


## 🤝 Contributing

This project is being developed sporadically by a 15yo student during their spare time (⁠ʘ⁠ᴗ⁠ʘ⁠✿⁠). Aether is still actively iterating and being polished. If you like this project, please consider giving it a ⭐ Star, or submit PRs and Issues to help make Aether even better!

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/R6R2131N5X)

[![Afdian](https://img.shields.io/badge/Afdian-Sponsor-946ce6?style=social&logo=afdian)](https://afdian.com/a/BaimoQilin)


## Special Thanks

- OpenAI Codex
- Google Gemini
- [Linux DO Community](https://linux.do/)


## Star History

<a href="https://www.star-history.com/?repos=Zhou-Shilin%2FAether&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=Zhou-Shilin/Aether&type=date&theme=dark&legend=top-left&sealed_token=EU5gsuVcs_Ravu88uM-u6K0mIGb0JVSVe65e7hxAoH_ZncZr6UgJy4gc1g-EF61t1btQdTyt7Nyo89r9dQvgFzXlIL8P9ebP6orOqbiVMs7vueE4DyTGaIWho_-VEiLYzE6mW76DqgnU00qG0i_JZmFL08ZPdWMRv0hEkUK9NQi_fBuUMqSOqYQNCMO6" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=Zhou-Shilin/Aether&type=date&legend=top-left&sealed_token=EU5gsuVcs_Ravu88uM-u6K0mIGb0JVSVe65e7hxAoH_ZncZr6UgJy4gc1g-EF61t1btQdTyt7Nyo89r9dQvgFzXlIL8P9ebP6orOqbiVMs7vueE4DyTGaIWho_-VEiLYzE6mW76DqgnU00qG0i_JZmFL08ZPdWMRv0hEkUK9NQi_fBuUMqSOqYQNCMO6" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=Zhou-Shilin/Aether&type=date&legend=top-left&sealed_token=EU5gsuVcs_Ravu88uM-u6K0mIGb0JVSVe65e7hxAoH_ZncZr6UgJy4gc1g-EF61t1btQdTyt7Nyo89r9dQvgFzXlIL8P9ebP6orOqbiVMs7vueE4DyTGaIWho_-VEiLYzE6mW76DqgnU00qG0i_JZmFL08ZPdWMRv0hEkUK9NQi_fBuUMqSOqYQNCMO6" />
 </picture>
</a>

---

## 🇧🇷 Adaptações (pt-BR)

Este fork (`deivid22srk/Aether-pt-BR`, branch `pt-br-adaptacao`) adapta o
[Aether](https://github.com/Zhou-Shilin/Aether) para português brasileiro:

1. **Tradução pt-BR** (`feat: traduz interface para pt-BR`)
   - Novo `shared/src/commonMain/composeResources/values-pt-rBR/strings.xml`
     com todas as 1.142 strings da interface (mesmas chaves do arquivo em inglês;
     placeholders `%1$s`/`%1$d` preservados), mais `values-pt-rBR/phone_use_overlay.xml`
     no módulo do app.
   - Novo idioma selecionável em **Configurações → Geral → Idioma**
     (`AppLanguage.PortugueseBrazilian`, tag `pt-BR`), com detecção automática
     quando o idioma do sistema é português e entrada em `locales_config.xml`.
   - Textos que estavam hardcoded no gerenciador de arquivos Alpine, na
     pré-visualização e no aviso do WebView foram movidos para `@string/...`.

2. **Permissão de armazenamento e acesso a pastas** (`feat: adiciona permissão de armazenamento e acesso a pastas`)
   - Manifesto declara `READ/WRITE_EXTERNAL_STORAGE` (`maxSdkVersion=32`),
     `READ_MEDIA_IMAGES/VIDEO/AUDIO` (Android 13+) e `MANAGE_EXTERNAL_STORAGE`.
   - `MdgGamesStorage` resolve a pasta `/storage/emulated/0/Download/mdg-emu-games/`,
     verifica `exists()`/`canRead()`, trata `SecurityException`/`FileNotFoundException`
     e abre `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` no Android 11+;
     no Android ≤10 usa as permissões legadas em tempo de execução.
   - Tela **Configurações → Pasta de jogos MDG** (`MdgGamesActivity`) explica em
     pt-BR por que o acesso é necessário, mostra o estado concedido/negado e
     lista os arquivos da pasta, avisando claramente quando ela não existe.
   - **Teste manual:** instalar o APK, abrir Configurações → Pasta de jogos MDG,
     tocar em “Conceder acesso”, ativar “Todos os arquivos” e voltar — os arquivos
     de `/storage/emulated/0/Download/mdg-emu-games/` devem ser listados.

3. **Imagens na interface** (`feat: exibe imagens na interface`)
   - Dependência Coil 3 (`coil-compose` + `coil-network-okhttp`) no módulo do app
     (o módulo `shared` já usava Coil 3.5).
   - Componente reutilizável `AetherImage`: aceita `File`, `Uri`, URL remota,
     caminho local, `ByteArray` e Base64 (pura ou `data:image/...;base64,...`),
     com cache em memória/disco do Coil e estados de carregamento/erro/placeholder.
   - A tela da pasta MDG exibe miniaturas das imagens encontradas; o Markdown de
     respostas da IA já renderizava imagens (`MarkdownRenderer`) e continua assim.

4. **GPU real no Alpine (Turnip/KGSL)** (`feat: usa GPU real (Turnip/KGSL) no Alpine`)
   - O proot já monta `/dev` do host, mas o Mesa stock do Alpine só enumera
     Vulkan via DRM e não enxerga a Adreno (KGSL), caindo no llvmpipe.
   - `AlpineGpu` instala no rootfs o overlay **Turnip para contêineres Android**
     (build lfdevs para Alpine arm64, com backend KGSL) em `/opt/aether-turnip`,
     reescreve o ICD e configura o ambiente: `TU_DEBUG=startkgsl`,
     `VK_ICD_FILENAMES=.../freedreno_icd.aarch64.json` e `LD_LIBRARY_PATH`.
   - A instalação é preguiçosa (primeiro comando, apenas se `/dev/kgsl-3d0`
     existir) e há um perfil instalável **GPU/Vulkan** em Configurações →
     Ambiente Alpine, além do comando `aether-gpu-info` dentro do Alpine.
   - No **Termux** (bionic), o caminho equivalente é instalar
     `mesa-vulkan-icd-freedreno-dri3` (repositórios tur/x11) e usar
     `TU_DEBUG=startkgsl`/`VK_ICD_FILENAMES` com `vulkaninfo`.

5. **GPU pelo driver do sistema (proprietário)** (`feat: usa GPU do sistema via helper Vulkan`)
   - Além do Turnip, o app traz o helper nativo `aether-gpu-helper`
     (`app/src/main/cpp/gpu_helper.cpp`, NDK/CMake) que usa o **Vulkan do
     sistema** (`libvulkan.so` → driver proprietário, ex.: Adreno) no processo
     Android/bionic — bibliotecas bionic não carregam em processos musl do
     Alpine, por isso o helper roda fora do rootfs e o Alpine apenas o executa.
   - O proot monta `/system`, `/vendor` e o diretório do helper em
     `/opt/aether-gpu-helper`; dentro do Alpine, `aether-gpu-system probe`
     enumera o device real e `aether-gpu-system render <saida.ppm>` renderiza
     offscreen na GPU, copia de volta e grava a imagem (com checksum).
   - `aether-gpu-info` mostra os dois caminhos: Turnip/KGSL e driver do sistema.

6. **CI do APK** (`ci: adiciona workflow de build do APK`)
   - `.github/workflows/build-apk.yml`: manual (`workflow_dispatch`) e em push
     para `main`/`pt-br-adaptacao`; JDK 17, Android SDK, cache Gradle/Node,
     `./gradlew :app:assembleDebug :app:assembleRelease` (release com assinatura
     fixa pt-BR) e upload dos APKs como artefato.

### Limitações conhecidas

- **Assinatura fixa do release:** o APK `release` é assinado com a chave em
  `signing/aether-ptbr.jks` (alias `aether`, senhas padrão no `app/build.gradle.kts`
  e sobrescrevíveis pelas variáveis `RELEASE_KEYSTORE_*`). Isso permite instalar
  atualizações por cima sem desinstalar. Atenção: como este repositório é público,
  a chave e a senha também são públicas — qualquer pessoa consegue assinar com a
  mesma identidade. Guarde um backup da chave; para restringir, remova-a do repo
  e passe a fornecê-la apenas via secrets do GitHub Actions.
- O `targetSdk` permanece 28 de propósito (execução do Alpine via ELF em
  armazenamento privado); por isso a concessão de “Todos os arquivos” depende
  do comportamento do dispositivo. Na Play Store, `MANAGE_EXTERNAL_STORAGE`
  exige justificativa própria e pode ser negado.
- Extensões de terceiros (pacotes zip instalados pelo usuário) mantêm o idioma
  original; strings internas de prompts do agente não foram traduzidas.

---

## 📄 License

This project is licensed under the **GPL-3.0 License**.

---

<p align="center">
  Built with ❤️ by Shilin "BaimoQilin" Zhou.
</p>
