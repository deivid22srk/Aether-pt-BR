package com.zhousl.aether.runtime

/**
 * Suporte a display dentro do Alpine para a IA conseguir *apresentar* uma
 * imagem ou janela na tela, apesar das limitações do sandbox:
 *
 * - Xvfb não tem DRI3 e `/dev/dri` no Android é o controlador de tela (MSM/DPU),
 *   não a GPU — não há render node DRM para a Adreno. Isso é estrutural e não
 *   precisa ser "consertado": o caminho para a GPU real é KGSL (Turnip/Zink).
 * - O Aether já usa `Xvnc :99` + noVNC para o Chrome (AlpineChromeController).
 *   Estes scripts reutilizam o mesmo display `:99`: sobem Xvfb (ou Xvnc, se só
 *   houver o tigervnc do perfil Chrome), abrem a imagem/app com feh/eog e
 *   capturam a tela com `aether-shot`, imprimindo o Markdown da captura para a
 *   IA embutir na resposta (a imagem aparece de verdade na conversa).
 * - Com o overlay Turnip presente, clientes GL usam Zink→Vulkan/KGSL
 *   (`GALLIUM_DRIVER=zink`, `TU_DEBUG=startkgsl`) mesmo no X virtual, sem DRI3.
 *
 * Pacotes (perfil "gpu", instalados pelo fluxo serializado de perfis):
 * xvfb, feh, scrot, imagemagick (+ vulkan-loader/tools, mesa-vulkan-freedreno).
 * Os scripts não executam `apk add` (evita o lock do banco do apk).
 */
object AlpineDisplay {
    const val DISPLAY_NUMBER = 99
    const val VIEWPORT_WIDTH = 1280
    const val VIEWPORT_HEIGHT = 800

    /** Shell executado uma vez no Alpine para (re)criar os scripts de display. */
    fun scriptsCommand(): String = """
        mkdir -p /usr/local/bin
        cat > /usr/local/bin/aether-display-start <<'AETHER_DISP_EOF'
        #!/bin/sh
        # Sobe (se preciso) o servidor X virtual :99. Pode ser usado com `.`
        # (source) para herdar DISPLAY e o ambiente de GPU neste shell.
        export DISPLAY=:99
        mkdir -p /tmp/.X11-unix
        if [ -f /opt/aether-turnip/usr/lib/libvulkan_freedreno.so ]; then
          export TU_DEBUG=startkgsl
          export GALLIUM_DRIVER=zink
          export LIBGL_ALWAYS_SOFTWARE=0
        fi
        if [ ! -S /tmp/.X11-unix/X99 ]; then
          rm -f /tmp/.X99-lock /tmp/.X11-unix/X99
          if command -v Xvfb >/dev/null 2>&1; then
            nohup Xvfb :99 -screen 0 1280x800x24 >/tmp/aether-xvfb.log 2>&1 &
            echo ${'$'}! > /tmp/aether-xvfb.pid
          elif command -v Xvnc >/dev/null 2>&1; then
            nohup Xvnc :99 -geometry 1280x800 -depth 24 -SecurityTypes None -localhost -rfbport 5901 -AlwaysShared -extension MIT-SHM -nolock -ac >/tmp/aether-xvnc.log 2>&1 &
            echo ${'$'}! > /tmp/aether-xvnc.pid
          else
            echo "aether-display-start: nenhum servidor X encontrado (instale o perfil GPU/Vulkan: xvfb; ou o perfil Chrome: tigervnc)" >&2
            return 127 2>/dev/null || exit 127
          fi
          attempt=0
          while [ ! -S /tmp/.X11-unix/X99 ] && [ "${'$'}attempt" -lt 50 ]; do
            sleep 0.1
            attempt=$((${'$'}attempt + 1))
          done
        fi
        if [ -S /tmp/.X11-unix/X99 ]; then
          echo "display :99 pronto (1280x800x24)"
        else
          echo "aether-display-start: display :99 nao respondeu (veja /tmp/aether-xvfb.log ou /tmp/aether-xvnc.log)" >&2
          return 1 2>/dev/null || exit 1
        fi
        AETHER_DISP_EOF
        cat > /usr/local/bin/aether-shot <<'AETHER_DISP_EOF'
        #!/bin/sh
        # Captura a tela do display :99 para PNG e imprime o Markdown para embutir na resposta.
        OUT="${'$'}{1:-/workspace/aether-screenshot.png}"
        export DISPLAY="${'$'}{DISPLAY:-:99}"
        mkdir -p "${'$'}(dirname "${'$'}OUT")"
        if command -v scrot >/dev/null 2>&1; then
          scrot -o "${'$'}OUT"
        elif command -v import >/dev/null 2>&1; then
          import -window root "${'$'}OUT"
        elif command -v xwd >/dev/null 2>&1 && command -v convert >/dev/null 2>&1; then
          xwd -root -silent | convert xwd:- png:"${'$'}OUT"
        else
          echo "aether-shot: instale scrot ou imagemagick (perfil GPU/Vulkan)" >&2
          exit 127
        fi
        ls -l "${'$'}OUT"
        printf '![Captura de tela](%s)\n' "${'$'}OUT"
        AETHER_DISP_EOF
        cat > /usr/local/bin/aether-show <<'AETHER_DISP_EOF'
        #!/bin/sh
        # Uso:
        #   aether-show <imagem> [--screenshot=path] [--wait=seg] [--keep]
        #   aether-show --run "<comando GUI>" [--screenshot=path] [--wait=seg] [--keep]
        # Abre a imagem/app no display virtual, captura a tela e imprime o
        # Markdown da captura. Com --keep o app continua aberto (visivel ao
        # vivo na tela Chrome/noVNC do Aether quando a sessao Xvnc esta ativa).
        SHOT=""
        WAIT=2
        KEEP=0
        RUN_CMD=""
        IMG=""
        for arg in "${'$'}@"; do
          case "${'$'}arg" in
            --screenshot=*) SHOT="${'$'}{arg#--screenshot=}" ;;
            --wait=*) WAIT="${'$'}{arg#--wait=}" ;;
            --keep) KEEP=1 ;;
            --run) RUN_CMD="__NEXT__" ;;
            *)
              if [ "${'$'}RUN_CMD" = "__NEXT__" ]; then RUN_CMD="${'$'}arg";
              elif [ -z "${'$'}RUN_CMD" ]; then IMG="${'$'}arg";
              else RUN_CMD="${'$'}RUN_CMD ${'$'}arg"; fi ;;
          esac
        done
        if [ -z "${'$'}SHOT" ]; then
          if [ -d /workspace ]; then SHOT=/workspace/aether-screenshot.png; else SHOT="${'$'}HOME/aether-screenshot.png"; fi
        fi
        . /usr/local/bin/aether-display-start
        APP_PID=""
        if [ -n "${'$'}RUN_CMD" ] && [ "${'$'}RUN_CMD" != "__NEXT__" ]; then
          echo "aether-show: executando: ${'$'}RUN_CMD"
          eval "${'$'}RUN_CMD" >/tmp/aether-show.log 2>&1 &
          APP_PID=${'$'}!
        elif [ -n "${'$'}IMG" ]; then
          if [ ! -f "${'$'}IMG" ]; then echo "aether-show: imagem nao encontrada: ${'$'}IMG" >&2; exit 1; fi
          case "${'$'}IMG" in
            /*) IMG_ABS="${'$'}IMG" ;;
            *) IMG_ABS="${'$'}(pwd)/${'$'}IMG" ;;
          esac
          if command -v feh >/dev/null 2>&1; then
            feh -F --auto-zoom "${'$'}IMG_ABS" >/tmp/aether-show.log 2>&1 &
            APP_PID=${'$'}!
          elif command -v eog >/dev/null 2>&1; then
            eog "${'$'}IMG_ABS" >/tmp/aether-show.log 2>&1 &
            APP_PID=${'$'}!
          elif command -v xdg-open >/dev/null 2>&1; then
            xdg-open "${'$'}IMG_ABS" >/tmp/aether-show.log 2>&1 &
            APP_PID=${'$'}!
          else
            echo "aether-show: nenhum visualizador (instale feh/eog pelo perfil GPU/Vulkan)" >&2
            exit 127
          fi
        else
          echo "uso: aether-show <imagem> | aether-show --run \"<comando>\"" >&2
          exit 2
        fi
        sleep "${'$'}WAIT"
        /usr/local/bin/aether-shot "${'$'}SHOT"
        if [ "${'$'}KEEP" != "1" ] && [ -n "${'$'}APP_PID" ]; then
          kill "${'$'}APP_PID" 2>/dev/null || true
        fi
        AETHER_DISP_EOF
        chmod +x /usr/local/bin/aether-display-start /usr/local/bin/aether-shot /usr/local/bin/aether-show
        echo "aether display scripts instalados (aether-display-start, aether-show, aether-shot)"
    """.trimIndent()
}
