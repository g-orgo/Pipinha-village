// Mantem o botao do Replay Viewer (ReplayMod / ReForged Play Mod) alinhado ao menu
// inicial do FancyMenu.
//
// O FancyMenu reposiciona os botoes vanilla pelo layout, mas nao consegue identificar
// o botao do ReplayMod (ele nao tem identificador universal), entao o mod calcula a
// posicao dele sozinho, na inicializacao da tela, e o botao acaba sobrepondo o menu.
//
// Este script coloca o botao do Replay Viewer na mesma coluna dos icones de
// acessibilidade e idioma (a direita dos botoes do menu), na linha do botao
// "Multiplayer", antes de cada frame da tela ser desenhado.
//
// Por que aqui em `startup_scripts` e nao em `client_scripts`:
// - `ClientEvents.tick` nao roda na tela inicial: o KubeJS sai do handler quando nao
//   existe mundo/jogador carregado (MinecraftClientMixin.kjs$postTickClient).
// - `ClientEvents.paintScreen` tem a mesma trava (Painter.guiScreenDraw).
// - `ForgeEvents` so e registrado nos scripts de startup (BuiltinKubeJSForgePlugin).
//
// ATENCAO: dentro de funcao, e principalmente dentro de `try`, usar `var` e nunca
// `const`/`let`. O Rhino do KubeJS estoura "redeclaration of var <nome>" quando o
// bloco declara const/let (ver decisions.md de 2026-10-29, entrada do Replay Viewer).

var REPLAY_BUTTON_CLASS_PREFIX = "com.replaymod.replay.handler.GuiHandler$";
var RENDER_EVENT = Java.loadClass("net.neoforged.neoforge.client.event.ScreenEvent$Render$Pre");
var REPLAY_VIEWER_KEY = "replaymod.gui.replayviewer";
var MULTIPLAYER_BUTTON_KEY = "menu.multiplayer";
var MODS_BUTTON_KEY = "fml.menu.mods";
var ACCESSIBILITY_BUTTON_KEY = "options.accessibility";

// Os botoes do menu tem 200 de largura no layout + 2 de respiro, entao a coluna dos
// icones fica 202 a direita do botao. So serve de reserva, o normal e pegar a coluna
// do proprio icone de acessibilidade.
var ICON_COLUMN_OFFSET = 202;

// Os icones vizinhos usam textura 32x32 com a moldura laranja de 24x24 no centro e o
// contorno branco do hover em volta (26x26). O ReplayMod desenha o icone dele com 3 de
// margem para dentro do botao, entao o botao tem 26x26: moldura igual a dos vizinhos e o
// icone cabe dentro dela.
var ICON_COLUMN_WIDTH = 32;
var REPLAY_BUTTON_SIZE = 26;
var RESOURCE_SUPPLIER_CLASS = "de.keksuccino.fancymenu.util.resource.ResourceSupplier";
var FANCYMENU_EVENT_HANDLER_CLASS = "de.keksuccino.fancymenu.util.event.acara.EventHandler";
var RENDER_WIDGET_EVENT_CLASS = "de.keksuccino.fancymenu.events.widget.RenderWidgetEvent$Pre";
var REPLAY_TEXTURE = "[source:local]/config/fancymenu/assets/btn_replay.png";
var REPLAY_HOVER_TEXTURE = "[source:local]/config/fancymenu/assets/btn_replay_hover.png";

var labels = null;
var loggedError = false;
var loggedPlacement = false;
var loggedStyleError = false;
var loggedStyle = false;
var textures = null;
var styledButton = null;
var styleListenerRegistered = false;

function widgetLabel(widget) {
  try {
    var message = widget.getMessage();
    return message == null ? null : message.getString();
  } catch (error) {
    return null;
  }
}

function loadLabels() {
  return {
    replayViewer: Component.translatable(REPLAY_VIEWER_KEY).getString(),
    multiplayer: Component.translatable(MULTIPLAYER_BUTTON_KEY).getString(),
    mods: Component.translatable(MODS_BUTTON_KEY).getString(),
    accessibility: Component.translatable(ACCESSIBILITY_BUTTON_KEY).getString(),
  };
}

// O FancyMenu guarda a posicao dos widgets que ele controla em customX/customY e o
// getX()/getY() do mixin passa a devolver esses campos. setPosition so mexe no campo
// vanilla, entao quando o FancyMenu ja marcou o widget e preciso gravar nos dois
// lugares (widget sem esses metodos apenas ignora).
function applyPosition(widget, x, y) {
  widget.setPosition(x, y);

  try {
    if (widget.getX() != x) {
      widget.setCustomXFancyMenu(x);
    }
    if (widget.getY() != y) {
      widget.setCustomYFancyMenu(y);
    }
  } catch (error) {
    // widget que nao e do FancyMenu
  }
}

function failStyle(error) {
  if (!loggedStyleError) {
    loggedStyleError = true;
    console.error("[Sunlit] Falha ao estilizar o botao do Replay Viewer: " + error);
  }
}

// Troca o fundo do botao (o sprite do resource pack) pela moldura laranja do menu, com o
// mesmo recurso que o FancyMenu usa nos botoes do layout. O get() a cada frame devolve a
// textura em cache e a recarrega depois de um F3+T.
//
// Tem que rodar no RenderWidgetEvent$Pre do FancyMenu, logo antes de o botao ser desenhado:
// a cada frame, depois do ScreenEvent$Render$Pre, o FancyMenu regrava o fundo de todos os
// botoes da tela e poe null nos que nao tem fundo no layout, como este.
function onWidgetRender(event) {
  if (loggedStyleError || styledButton == null) {
    return;
  }

  try {
    var widget = event.getWidget();
    if (widget !== styledButton) {
      return;
    }

    var normal = textures.normal.get();
    var hover = textures.hover.get();
    widget.setCustomBackgroundNormalFancyMenu(normal);
    widget.setCustomBackgroundHoverFancyMenu(hover);

    // A textura carrega em segundo plano, entao so registra quando ja da para desenhar.
    if (!loggedStyle && normal != null && normal.getResourceLocation() != null) {
      loggedStyle = true;
      console.info(
        "[Sunlit] Moldura do Replay Viewer aplicada: " +
          normal.getResourceLocation() +
          ", tamanho " +
          widget.getWidth() +
          "x" +
          widget.getHeight()
      );
    }
  } catch (error) {
    failStyle(error);
  }
}

// Ajusta o tamanho e deixa o botao marcado para receber a moldura no onWidgetRender. Se
// falhar, o botao fica no visual original do mod.
function applyStyle(widget) {
  if (loggedStyleError) {
    return;
  }

  try {
    if (textures == null) {
      var ResourceSupplier = Java.loadClass(RESOURCE_SUPPLIER_CLASS);
      textures = {
        normal: ResourceSupplier.image(REPLAY_TEXTURE),
        hover: ResourceSupplier.image(REPLAY_HOVER_TEXTURE),
      };
    }

    if (!styleListenerRegistered) {
      var EventHandler = Java.loadClass(FANCYMENU_EVENT_HANDLER_CLASS);
      var RenderWidgetEvent = Java.loadClass(RENDER_WIDGET_EVENT_CLASS);
      EventHandler.INSTANCE.registerListener(onWidgetRender, RenderWidgetEvent);
      styleListenerRegistered = true;
    }

    styledButton = widget;

    if (widget.getWidth() != REPLAY_BUTTON_SIZE || widget.getHeight() != REPLAY_BUTTON_SIZE) {
      widget.setWidth(REPLAY_BUTTON_SIZE);
      widget.setHeight(REPLAY_BUTTON_SIZE);
    }
  } catch (error) {
    failStyle(error);
  }
}

function placeReplayButton(screen) {
  if (screen == null) {
    return;
  }

  if (labels == null) {
    labels = loadLabels();
  }

  var replayButton = null;
  var multiplayerButton = null;
  var modsButton = null;
  var accessibilityButton = null;

  var children = screen.children();
  for (var i = 0; i < children.size(); i++) {
    var widget = children.get(i);
    var className = null;
    try {
      className = String(widget).split("@")[0];
    } catch (error) {
      continue;
    }
    var label = widgetLabel(widget);

    if (className.indexOf(REPLAY_BUTTON_CLASS_PREFIX) == 0) {
      // Na tela inicial o botao do Replay Viewer nao tem texto (so tooltip). O botao
      // "Sair do replay" da tela de pausa tem texto e nao deve ser movido.
      // `label == ""` (e nao `label.length`) porque o texto pode chegar como texto do
      // Java ou como texto do proprio Rhino, e a comparacao por conteudo funciona nos dois.
      if (label == null || label == "" || label == labels.replayViewer) {
        replayButton = widget;
      }
      continue;
    }

    if (label == null) {
      continue;
    }
    if (label == labels.replayViewer) {
      // Reserva para outra versao do mod, que desenha o botao com texto.
      replayButton = widget;
    } else if (label == labels.multiplayer) {
      multiplayerButton = widget;
    } else if (label == labels.mods) {
      modsButton = widget;
    } else if (label == labels.accessibility) {
      accessibilityButton = widget;
    }
  }

  var anchor = multiplayerButton != null ? multiplayerButton : modsButton;
  if (replayButton == null || anchor == null) {
    return;
  }

  applyStyle(replayButton);

  var columnX =
    accessibilityButton != null
      ? accessibilityButton.getX()
      : anchor.getX() + ICON_COLUMN_OFFSET;
  var columnWidth =
    accessibilityButton != null ? accessibilityButton.getWidth() : ICON_COLUMN_WIDTH;
  var x = columnX + Math.round((columnWidth - replayButton.getWidth()) / 2);
  var y = anchor.getY() + Math.round((anchor.getHeight() - replayButton.getHeight()) / 2);

  if (replayButton.getX() == x && replayButton.getY() == y) {
    return;
  }

  var before = replayButton.getX() + "," + replayButton.getY();
  applyPosition(replayButton, x, y);

  if (!loggedPlacement) {
    loggedPlacement = true;
    console.info(
      "[Sunlit] Botao do Replay Viewer: " +
        before +
        " -> " +
        replayButton.getX() +
        "," +
        replayButton.getY() +
        " (tela " +
        String(screen).split("@")[0] +
        ", ancora " +
        anchor.getX() +
        "," +
        anchor.getY() +
        ", tamanho " +
        replayButton.getWidth() +
        "x" +
        replayButton.getHeight() +
        ")"
    );
  }
}

function onScreenRender(event) {
  try {
    placeReplayButton(event.getScreen());
  } catch (error) {
    if (!loggedError) {
      loggedError = true;
      console.error("[Sunlit] Falha ao reposicionar o botao do Replay Viewer: " + error);
    }
  }
}

try {
  NativeEvents.onEvent(RENDER_EVENT, onScreenRender);
} catch (error) {
  // Servidor dedicado nao tem tela de cliente; no cliente isso nao deve acontecer.
  console.warn("[Sunlit] Botao do Replay Viewer nao registrado: " + error);
}
