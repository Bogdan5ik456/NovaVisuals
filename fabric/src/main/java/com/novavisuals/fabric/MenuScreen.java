package com.novavisuals.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Меню Nova Visuals (відкривається правим Shift). */
public class MenuScreen extends Screen {
    private static final int W = 380, H = 250, ROWH = 34;
    private static final int BG = 0xF00B0B0F, SIDE = 0xFF14141A, CARD = 0xFF1E1B2E, MUTED = 0xFF9A93B3, OFF = 0xFF2C2745;
    private int VIOLET = 0xFF7A2CF7, NEON = 0xFFB855FF, SOFT = 0xFFE0A3FF;   // колір меню (тема)
    private float s = 1f, applied = 1f;
    private String dragId = null;
    private static final String[] TABS = {"Visuals", "HUD", "Utilities", "Markers", "Friends", "Configs", "Menu", "Hands", "Particles", "Players", "Косметика"};

    private record Row(String title, String desc, BooleanSupplier on, Runnable toggle, Supplier<String> val, Runnable cycle) { }

    /** Повзунки: назва рядка -> діапазон. Під час перетягування руки чи неба меню стає прозорим, повзунки лишаються. */
    private static final java.util.Map<String, float[]> SLIDERS = java.util.Map.ofEntries(
            java.util.Map.entry("Menu Scale", new float[]{0.6f, 1.6f}), java.util.Map.entry("Hand X", new float[]{-0.6f, 0.6f}),
            java.util.Map.entry("Hand Y", new float[]{-0.6f, 0.6f}), java.util.Map.entry("Hand Z", new float[]{-0.6f, 0.6f}),
            java.util.Map.entry("Hand Size", new float[]{0.5f, 1.5f}), java.util.Map.entry("Sky Red", new float[]{0f, 1f}),
            java.util.Map.entry("Sky Green", new float[]{0f, 1f}), java.util.Map.entry("Sky Blue", new float[]{0f, 1f}),
            java.util.Map.entry("Color Red", new float[]{0f, 1f}), java.util.Map.entry("Color Green", new float[]{0f, 1f}),
            java.util.Map.entry("Color Blue", new float[]{0f, 1f}), java.util.Map.entry("Particle Size", new float[]{0.5f, 3f}),
            java.util.Map.entry("Amount", new float[]{0.3f, 2.5f}), java.util.Map.entry("Speed", new float[]{0.3f, 2.5f}),
            java.util.Map.entry("Enchant Red", new float[]{0f, 1f}), java.util.Map.entry("Enchant Green", new float[]{0f, 1f}),
            java.util.Map.entry("Enchant Blue", new float[]{0f, 1f}),
            java.util.Map.entry("Fog Red", new float[]{0f, 1f}), java.util.Map.entry("Fog Green", new float[]{0f, 1f}),
            java.util.Map.entry("Fog Blue", new float[]{0f, 1f}),
            java.util.Map.entry("Cos Red", new float[]{0f, 1f}), java.util.Map.entry("Cos Green", new float[]{0f, 1f}),
            java.util.Map.entry("Cos Blue", new float[]{0f, 1f}), java.util.Map.entry("Cos Scale", new float[]{0.6f, 1.6f}));

    private static float get(String id) {
        Settings.Data d = Settings.d;
        return switch (id) {
            case "Menu Scale" -> d.menuScaleF; case "Hand X" -> d.handXf; case "Hand Y" -> d.handYf; case "Hand Z" -> d.handZf;
            case "Hand Size" -> d.handSizeF; case "Sky Red" -> d.skyR; case "Sky Green" -> d.skyG; case "Sky Blue" -> d.skyB;
            case "Color Red" -> d.fxR; case "Color Green" -> d.fxG; case "Color Blue" -> d.fxB;
            case "Enchant Red" -> d.glintR; case "Enchant Green" -> d.glintG; case "Enchant Blue" -> d.glintB;
            case "Fog Red" -> d.fogR; case "Fog Green" -> d.fogG; case "Fog Blue" -> d.fogB;
            case "Cos Red" -> d.cosR; case "Cos Green" -> d.cosG; case "Cos Blue" -> d.cosB; case "Cos Scale" -> d.cosScale;
            case "Particle Size" -> d.fxSize; case "Amount" -> d.fxAmount; default -> d.fxSpeed;
        };
    }

    private static void set(String id, float v) {
        Settings.Data d = Settings.d;
        switch (id) {
            case "Menu Scale" -> d.menuScaleF = v; case "Hand X" -> d.handXf = v; case "Hand Y" -> d.handYf = v;
            case "Hand Z" -> d.handZf = v; case "Hand Size" -> d.handSizeF = v; case "Sky Red" -> d.skyR = v;
            case "Sky Green" -> d.skyG = v; case "Sky Blue" -> d.skyB = v;
            case "Color Red" -> d.fxR = v; case "Color Green" -> d.fxG = v; case "Color Blue" -> d.fxB = v;
            case "Enchant Red" -> d.glintR = v; case "Enchant Green" -> d.glintG = v; case "Enchant Blue" -> d.glintB = v;
            case "Fog Red" -> d.fogR = v; case "Fog Green" -> d.fogG = v; case "Fog Blue" -> d.fogB = v;
            case "Cos Red" -> d.cosR = v; case "Cos Green" -> d.cosG = v; case "Cos Blue" -> d.cosB = v; case "Cos Scale" -> d.cosScale = v;
            case "Particle Size" -> d.fxSize = v; case "Amount" -> d.fxAmount = v; default -> d.fxSpeed = v;
        }
    }

    private static String fmt(String id, float v) {
        if (id.equals("Cos Scale")) return Math.round(v * 100) + "%";
        if (id.startsWith("Cos")) return String.valueOf(Math.round(v * 255));
        if (id.equals("Menu Scale") || id.equals("Hand Size")) return Math.round(v * 100) + "%";
        if (id.startsWith("Sky") || id.startsWith("Color") || id.startsWith("Enchant") || id.startsWith("Fog")) return String.valueOf(Math.round(v * 255));
        if (id.equals("Particle Size") || id.equals("Amount") || id.equals("Speed")) return String.format("%.1f", v);
        return String.format("%+.2f", v);
    }

    private boolean fade() { return dragId != null && (dragId.startsWith("Hand") || dragId.startsWith("Sky") || dragId.startsWith("Enchant") || dragId.startsWith("Fog") || dragId.startsWith("Cos")); }

    private static int addType = 0, addPal = 0;
    private static final String SITE_REQ = "Запит (сайт): ";
    private int netVer = -1;
    private int x0, y0, tab = 0, scroll = 0;
    private EditBox input;
    private final List<Row> rows = new ArrayList<>();
    private String hint = "";
    private boolean listening = false;
    private String pendingCmd = "";

    private static String keyName(int key) {
        try { return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString(); }
        catch (Exception e) { return "KEY " + key; }
    }

    private static int nextTab = 0;

    public MenuScreen() { super(new TextComponent("Nova Visuals")); tab = nextTab; nextTab = 0; }

    /** Відкриває меню на вказаній вкладці (повернення з режиму редагування HUD). */
    public static void openAt(int t) { nextTab = t; Minecraft.getInstance().setScreen(new MenuScreen()); }

    @Override
    protected void init() {
        layout();
        input = new EditBox(this.font, x0 + 110, y0 + H - 30, 150, 16, new TextComponent(""));
        input.setMaxLength(260);
        addRenderableWidget(input);
        layout();
        build();
    }

    /** Масштаб, тема й позиція (рахується щокадру, бо ти можеш їх змінити в меню). */
    private void layout() {
        if (dragId == null) applied = Math.max(0.6f, Math.min(1.6f, Settings.d.menuScaleF));   // під час перетягування масштаб не змінюємо
        s = applied;
        int[] t = Settings.THEMES[Settings.d.theme];
        VIOLET = t[0]; NEON = t[1]; SOFT = t[2];
        x0 = (int) (width / s - W) / 2;
        y0 = (int) (height / s - H) / 2;
        if (input != null) { input.x = x0 + 110; input.y = y0 + H - 30; }
    }

    private boolean hasInput() { return (tab >= 2 && tab <= 5) || tab == 10; }
    private int viewBottom() { return y0 + H - (hasInput() ? 40 : 10); }
    private int viewH() { return viewBottom() - (y0 + 10); }

    private void build() {
        rows.clear();
        Settings.Data d = Settings.d;
        input.visible = hasInput();
        listening = false;
        input.setValue("");
        switch (tab) {
            case 0 -> {
                rows.add(new Row("Custom World", "Час доби: день, захід, ніч (тільки для тебе)", () -> d.timeOn, () -> d.timeOn = !d.timeOn,
                        () -> Settings.TIME_NAMES[d.timeIdx], () -> d.timeIdx = (d.timeIdx + 1) % Settings.TIMES.length));
                rows.add(new Row("Custom Sky", "Колір неба й туману", () -> d.fogOn, () -> d.fogOn = !d.fogOn,
                        () -> Settings.FOG_NAMES[d.fogIdx], () -> d.fogIdx = (d.fogIdx + 1) % Settings.FOG.length));
                rows.add(new Row("Sky Custom", "Свій колір неба (повзунки нижче)", () -> d.skyCustom, () -> d.skyCustom = !d.skyCustom, null, null));
                rows.add(new Row("Sky Red", "Червоний", null, null, null, null));
                rows.add(new Row("Sky Green", "Зелений", null, null, null, null));
                rows.add(new Row("Sky Blue", "Синій", null, null, null, null));
                rows.add(new Row("Fog Custom", "Свій колір туману (повзунки нижче)", () -> d.fogCustom, () -> d.fogCustom = !d.fogCustom, null, null));
                rows.add(new Row("Fog Red", "Туман: червоний", null, null, null, null));
                rows.add(new Row("Fog Green", "Туман: зелений", null, null, null, null));
                rows.add(new Row("Fog Blue", "Туман: синій", null, null, null, null));
                rows.add(new Row("Optimize FPS", "Швидка графіка, менша дальність, без V-Sync", null, null,
                        () -> d.optimized ? "Restore" : "Optimize", Optimizer::toggle));
                rows.add(new Row("Crosshair", "Власний приціл", () -> d.crosshair, () -> d.crosshair = !d.crosshair,
                        () -> Settings.STYLE_NAMES[d.crosshairStyle], () -> d.crosshairStyle = (d.crosshairStyle + 1) % 4));
                rows.add(new Row("Crosshair Size", "Розмір прицілу", () -> true, null,
                        () -> d.crosshairScale + "x", () -> d.crosshairScale = d.crosshairScale % 4 + 1));
                rows.add(new Row("Crosshair Color", "Колір прицілу", () -> true, null,
                        () -> Settings.COLOR_NAMES[d.crosshairColor], () -> d.crosshairColor = (d.crosshairColor + 1) % 5));
                rows.add(new Row("Zoom", "Утримуй C для наближення", () -> d.zoom, () -> d.zoom = !d.zoom,
                        () -> Settings.ZOOM_NAMES[d.zoomLevel], () -> d.zoomLevel = (d.zoomLevel + 1) % 4));
                rows.add(new Row("Fullbright", "Максимальна яскравість", () -> d.fullbright, () -> d.fullbright = !d.fullbright, null, null));
                rows.add(new Row("Item Glow", "Іскри над предметами на землі поруч", () -> d.itemGlow, () -> d.itemGlow = !d.itemGlow, null, null));
                rows.add(new Row("Water Splash", "Бризки при стрибку у воду", () -> d.splashFx, () -> d.splashFx = !d.splashFx, null, null));
                rows.add(new Row("Custom Enchant", "Свій колір блиску чарів на броні й предметах", () -> d.glintOn, () -> d.glintOn = !d.glintOn, null, null));
                rows.add(new Row("Enchant Rainbow", "Райдужний блиск чарів", () -> d.glintRainbow, () -> d.glintRainbow = !d.glintRainbow, null, null));
                rows.add(new Row("Enchant Red", "Блиск: червоний", null, null, null, null));
                rows.add(new Row("Enchant Green", "Блиск: зелений", null, null, null, null));
                rows.add(new Row("Enchant Blue", "Блиск: синій", null, null, null, null));




            }
            case 1 -> {
                rows.add(new Row("FPS", "Показувати кадри на секунду", () -> d.showFps, () -> d.showFps = !d.showFps, null, null));
                rows.add(new Row("Coordinates", "Координати й напрям", () -> d.showCoords, () -> d.showCoords = !d.showCoords, null, null));
                rows.add(new Row("Markers", "Список маркерів із відстанню", () -> d.showMarkers, () -> d.showMarkers = !d.showMarkers, null, null));
                rows.add(new Row("Clock", "Реальний час", () -> d.showClock, () -> d.showClock = !d.showClock, null, null));
                rows.add(new Row("Cooldowns", "Смужки кулдаунів над хотбаром", () -> d.cooldowns, () -> d.cooldowns = !d.cooldowns, null, null));
                rows.add(new Row("Armor", "Броня й міцність справа", () -> d.showArmor, () -> d.showArmor = !d.showArmor, null, null));
                rows.add(new Row("Health", "Здоров’я: твоє і цілі під прицілом", () -> d.showHealth, () -> d.showHealth = !d.showHealth, null, null));
                rows.add(new Row("World Time", "Час у світі: година й день", () -> d.showWorldTime, () -> d.showWorldTime = !d.showWorldTime, null, null));
                rows.add(new Row("Edit HUD", "Перетягни віджети мишею; меню зникає, поки редагуєш", null, null, () -> "Відкрити", () -> Minecraft.getInstance().setScreen(new HudEditScreen(1))));
                rows.add(new Row("Info", "Рядок-таблетки: FPS, пінг, час, координати", () -> d.infoOn, () -> d.infoOn = !d.infoOn, null, null));
                rows.add(new Row("Potions", "Ефекти зілля з таймерами", () -> d.potionsOn, () -> d.potionsOn = !d.potionsOn, null, null));
                rows.add(new Row("Enchants", "Чари предмета в руці", () -> d.enchantsOn, () -> d.enchantsOn = !d.enchantsOn, null, null));
                rows.add(new Row("Enchants: броня", "Показувати чари броні теж", () -> d.enchArmor, () -> d.enchArmor = !d.enchArmor, null, null));
                rows.add(new Row("Keystrokes", "WASD, миша й CPS", () -> d.keysOn, () -> d.keysOn = !d.keysOn, null, null));
                rows.add(new Row("PvP Stats", "Комбо й дистанція удару", () -> d.pvpOn, () -> d.pvpOn = !d.pvpOn, null, null));
                rows.add(new Row("Cooldown List", "Перли, яблука, щит: список кулдаунів", () -> d.cdOn, () -> d.cdOn = !d.cdOn, null, null));
                rows.add(new Row("Counters", "Тотеми, перли, яблука, кристали", () -> d.countersOn, () -> d.countersOn = !d.countersOn, null, null));
                rows.add(new Row("Keybinds", "Список клавіш і біндів", () -> d.keybindsOn, () -> d.keybindsOn = !d.keybindsOn, null, null));
                rows.add(new Row("Shulker Held", "Вміст шалкера в руці", () -> d.shulkerOn, () -> d.shulkerOn = !d.shulkerOn, null, null));
                rows.add(new Row("Shulker Preview", "Навів на шалкер: сітка; V: велике вікно", () -> d.shulkerHover, () -> d.shulkerHover = !d.shulkerHover, null, null));
                rows.add(new Row("Shulker Color", "Панель у кольорі шалкера", () -> d.shulkerTint, () -> d.shulkerTint = !d.shulkerTint, null, null));
            }
            case 2 -> {
                rows.add(new Row("Chat Time", "Час перед кожним повідомленням", () -> d.chatTime, () -> d.chatTime = !d.chatTime, null, null));
                rows.add(new Row("No Fire Overlay", "Прибрати вогонь на екрані", () -> d.noFire, () -> d.noFire = !d.noFire, null, null));
                for (Settings.Bind b : new ArrayList<>(d.binds))
                    rows.add(new Row("Бінд: " + keyName(b.key), b.cmd, null, null, () -> "Видалити", () -> { d.binds.remove(b); Settings.save(); build(); }));
            }
            case 4 -> {
                netVer = NovaNet.version;
                rows.add(new Row("Nova Site", NovaNet.linked() ? "Підключено: " + NovaNet.user : "Не підключено (лаунчер → Профіль)", null, null, () -> "Оновити", NovaNet::refresh));
                for (String who : NovaNet.incoming)
                    rows.add(new Row(SITE_REQ + who, "ЛКМ - прийняти, ПКМ - відхилити", null, null, () -> "Прийняти", () -> NovaNet.action("accept", who)));
                for (NovaNet.Friend f : NovaNet.friends)
                    rows.add(new Row(f.name, f.online ? (f.inGame ? "Онлайн: у грі" + (f.server.isEmpty() ? "" : " · " + f.server) : "Онлайн: лаунчер") : "Офлайн",
                            null, null, () -> "Видалити", () -> NovaNet.action("remove", f.name)));
                rows.add(new Row("Friends Online", "Показувати друзів, які зараз на сервері", () -> d.showFriends, () -> d.showFriends = !d.showFriends, null, null));
                rows.add(new Row("Friend Request", "Надсилати запит при додаванні", () -> d.friendReq, () -> d.friendReq = !d.friendReq,
                        () -> Settings.FRIEND_CMD_NAMES[d.friendCmd], () -> d.friendCmd = (d.friendCmd + 1) % 4));
                rows.add(new Row("Auto /tpa", "Приймати /tpa лише від друзів", () -> d.autoTpa, () -> d.autoTpa = !d.autoTpa, null, null));
                for (String who : new ArrayList<>(d.pending))
                    rows.add(new Row("Запит: " + who, "ЛКМ - прийняти, ПКМ - відхилити", null, null, () -> "Прийняти", () -> {
                        Minecraft mc = Minecraft.getInstance();
                        d.pending.remove(who);
                        if (!d.friends.contains(who)) d.friends.add(who);
                        if (mc.player != null) mc.player.chat("/msg " + who + " [Nova Visuals] NV-FRIEND-OK " + mc.player.getName().getString());
                        Settings.save();
                        build();
                    }));
                for (String f : new ArrayList<>(d.friends))
                    rows.add(new Row(f, "Друг", null, null, () -> "Видалити", () -> { d.friends.remove(f); Settings.save(); build(); }));
            }
            case 5 -> {
                for (String c : new ArrayList<>(d.configs.keySet()))
                    rows.add(new Row(c, "ЛКМ - завантажити, ПКМ - видалити", null, null, () -> "Завантажити",
                            () -> { Settings.loadConfig(c); build(); }));
            }
            case 6 -> {
                rows.add(new Row("Menu Scale", "Перетягни повзунок", null, null, null, null));
                rows.add(new Row("Menu Color", "Колір кнопок і меню", () -> true, null, () -> Settings.THEME_NAMES[d.theme], () -> d.theme = (d.theme + 1) % 6));
                rows.add(new Row("Main Menu", "Головне меню Nova Visuals у грі", () -> d.customTitle, () -> d.customTitle = !d.customTitle, null, null));
                rows.add(new Row("Language", "Мова головного меню", () -> true, null,
                        () -> "uk".equals(d.lang) ? "Українська" : "English", () -> d.lang = "uk".equals(d.lang) ? "en" : "uk"));
                rows.add(new Row("Show NV Tag", "Казати серверу, що в тебе Nova Visuals (мітка NV)", () -> d.announce, () -> d.announce = !d.announce, null, null));
            }
            case 7 -> {
                rows.add(new Row("Custom Hand", "Позиція й розмір руки (повзунки нижче)", () -> d.handOn, () -> d.handOn = !d.handOn, null, null));
                rows.add(new Row("Hand Animation", "Анімація предметів у руках", () -> d.handAnim != 0, () -> d.handAnim = d.handAnim == 0 ? 1 : 0,
                        () -> Settings.HAND_ANIM_NAMES[d.handAnim], () -> d.handAnim = (d.handAnim + 1) % Settings.HAND_ANIM_NAMES.length));
                rows.add(new Row("Hand X", "Вліво / вправо", null, null, null, null));
                rows.add(new Row("Hand Y", "Вниз / вгору", null, null, null, null));
                rows.add(new Row("Hand Z", "Ближче / далі", null, null, null, null));
                rows.add(new Row("Hand Size", "Розмір руки", null, null, null, null));
            }
            case 8 -> {
                rows.add(new Row("Hit Particles", "Частинки при ударі", () -> d.hitFx, () -> d.hitFx = !d.hitFx,
                        () -> Settings.PART_NAMES[d.hitStyle], () -> d.hitStyle = (d.hitStyle + 1) % Settings.PART_NAMES.length));
                rows.add(new Row("Hit Shape", "Форма при ударі", () -> true, null,
                        () -> Settings.HIT_SHAPES[d.hitShape], () -> d.hitShape = (d.hitShape + 1) % Settings.HIT_SHAPES.length));
                rows.add(new Row("Hit Highlight", "Підсвічує ціль, яку вдарив (не крізь стіни)", () -> d.hitHighlight, () -> d.hitHighlight = !d.hitHighlight, null, null));
                rows.add(new Row("Kill Effect", "Ефект при вбивстві: моби й гравці", () -> d.killFx, () -> d.killFx = !d.killFx,
                        () -> Settings.PART_NAMES[d.killStyle], () -> d.killStyle = (d.killStyle + 1) % Settings.PART_NAMES.length));
                rows.add(new Row("Kill Shape", "Форма ефекту вбивства", () -> true, null,
                        () -> Settings.KILL_SHAPES[d.killShape], () -> d.killShape = (d.killShape + 1) % Settings.KILL_SHAPES.length));
                rows.add(new Row("Kill Sound", "Звук при вбивстві", () -> d.killSound, () -> d.killSound = !d.killSound, null, null));
                rows.add(new Row("Kill Any", "Ефект при смерті будь-кого поруч", () -> d.killAny, () -> d.killAny = !d.killAny, null, null));
                rows.add(new Row("Rainbow", "Райдужний колір (для типу Dust)", () -> d.fxRainbow, () -> d.fxRainbow = !d.fxRainbow, null, null));
                rows.add(new Row("Color Red", "Колір Dust: червоний", null, null, null, null));
                rows.add(new Row("Color Green", "Колір Dust: зелений", null, null, null, null));
                rows.add(new Row("Color Blue", "Колір Dust: синій", null, null, null, null));
                rows.add(new Row("Particle Size", "Розмір частинок Dust", null, null, null, null));
                rows.add(new Row("Amount", "Кількість частинок", null, null, null, null));
                rows.add(new Row("Speed", "Швидкість частинок", null, null, null, null));
                rows.add(new Row("Test Effects", "Показати ефекти перед тобою", null, null, () -> "Test", () -> Fx.test(Minecraft.getInstance())));
            }
            case 9 -> {
                rows.add(new Row("Nearby Players", "Гравці поруч: сторона й метри (клавіша V - режим)", () -> d.radarOn, () -> d.radarOn = !d.radarOn,
                        () -> Settings.RADAR_MODES[d.radarMode], () -> d.radarMode = (d.radarMode + 1) % Settings.RADAR_MODES.length));
                rows.add(new Row("Radar Range", "Дальність (лише гравці, яких бачить клієнт)", () -> true, null,
                        () -> Settings.RADAR_RANGES[d.radarRange] + "м", () -> d.radarRange = (d.radarRange + 1) % Settings.RADAR_RANGES.length));
                rows.add(new Row("Max Players", "Скільки гравців показувати", () -> true, null,
                        () -> String.valueOf(Settings.RADAR_MAX[d.radarMax]), () -> d.radarMax = (d.radarMax + 1) % Settings.RADAR_MAX.length));
                rows.add(new Row("Friends Only", "Показувати лише друзів", () -> d.radarFriendsOnly, () -> d.radarFriendsOnly = !d.radarFriendsOnly, null, null));
                rows.add(new Row("Radar Health", "Здоров'я гравців", () -> d.radarHealth, () -> d.radarHealth = !d.radarHealth, null, null));
                rows.add(new Row("Radar Side", "Сторона світу (Пн, Пд, Сх, Зх)", () -> d.radarSide, () -> d.radarSide = !d.radarSide, null, null));
                rows.add(new Row("Radar Items", "Що в руках і на гравці (зброя й броня)", () -> d.radarItems, () -> d.radarItems = !d.radarItems, null, null));
                rows.add(new Row("Radar Coords", "Координати гравців у блоках", () -> d.radarCoords, () -> d.radarCoords = !d.radarCoords, null, null));
                rows.add(new Row("Radar Memory", "Остання позиція гравця, що відійшов далеко", () -> d.radarMemory != 0, () -> d.radarMemory = d.radarMemory == 0 ? 2 : 0,
                        () -> Settings.MEMORY_NAMES[d.radarMemory], () -> d.radarMemory = (d.radarMemory + 1) % Settings.MEMORY_NAMES.length));
            }
            case 10 -> {
                rows.add(new Row("Косметика", "Показувати косметику (бачиш тільки ти)", () -> d.cosOn, () -> d.cosOn = !d.cosOn, null, null));
                rows.add(new Row("Крила", "Вибір крил; кожне натискання - наступні", () -> d.cosWings != 0, () -> d.cosWings = d.cosWings == 0 ? 1 : 0,
                        () -> CosmeticDefs.name(0, d.cosWings), () -> d.cosWings = CosmeticDefs.next(0, d.cosWings)));
                rows.add(new Row("Капелюх", "Корони, шоломи, роги", () -> d.cosHat != 0, () -> d.cosHat = d.cosHat == 0 ? 1 : 0,
                        () -> CosmeticDefs.name(1, d.cosHat), () -> d.cosHat = CosmeticDefs.next(1, d.cosHat)));
                rows.add(new Row("Зброя", "Сяйво навколо зброї в руці", () -> d.cosWeapon != 0, () -> d.cosWeapon = d.cosWeapon == 0 ? 1 : 0,
                        () -> CosmeticDefs.name(2, d.cosWeapon), () -> d.cosWeapon = CosmeticDefs.next(2, d.cosWeapon)));
                rows.add(new Row("Палітра", "Колір частинок анімацій і сяйва", () -> true, null,
                        () -> CosmeticDefs.PAL_NAMES[d.cosPal], () -> d.cosPal = (d.cosPal + 1) % CosmeticDefs.PAL_NAMES.length));
                rows.add(new Row("Cos Red", "Відтінок крил і капелюха: червоний", null, null, null, null));
                rows.add(new Row("Cos Green", "Відтінок: зелений", null, null, null, null));
                rows.add(new Row("Cos Blue", "Відтінок: синій", null, null, null, null));
                rows.add(new Row("Cos Scale", "Розмір крил і капелюха", null, null, null, null));
                rows.add(new Row("Свічення", "Повна яскравість у темряві", () -> d.cosGlow, () -> d.cosGlow = !d.cosGlow, null, null));
                rows.add(new Row("Помах крил", "Крила рухаються", () -> d.cosFlap, () -> d.cosFlap = !d.cosFlap, null, null));
                rows.add(new Row("Анімація: Емоція танцю", "Клавіша G запускає танець із нотами", () -> d.animDance, () -> d.animDance = !d.animDance, null, null));
                rows.add(new Row("Анімація: Медитація", "Присядь і стій: аура навколо", () -> d.animMeditate, () -> d.animMeditate = !d.animMeditate, null, null));
                rows.add(new Row("Анімація: Летюче сяйво", "Шлейф під час польоту", () -> d.animFly, () -> d.animFly = !d.animFly, null, null));
                rows.add(new Row("Анімація: Сліди", "Сліди при ходьбі", () -> d.animTrail, () -> d.animTrail = !d.animTrail, null, null));
                rows.add(new Row("Анімація: AFK", "Аура й «z», коли стоїш без руху", () -> d.animAfk, () -> d.animAfk = !d.animAfk, null, null));
                rows.add(new Row("Анімація: Ефект удару", "Частинки при ударі (Particles → Hit)", () -> d.hitFx, () -> d.hitFx = !d.hitFx, null, null));
                rows.add(new Row("Ефект вбивства", "Кривавий сплеск, душі ворога, вибух частинок", () -> d.cosKill != 0, () -> { d.cosKill = d.cosKill == 0 ? 1 : 0; CosFx.applyKill(d.cosKill); },
                        () -> d.cosKill == 0 ? "Свій" : CosmeticDefs.KILL_NAMES[d.cosKill - 1], () -> { d.cosKill = (d.cosKill + 1) % 4; CosFx.applyKill(d.cosKill); }));
                rows.add(new Row("Додати: тип", "Що ти додаєш", () -> true, null, () -> CosmeticDefs.TYPE_NAMES[addType], () -> addType = (addType + 1) % 3));
                rows.add(new Row("Додати: вигляд", "Колір частинок нової косметики", () -> true, null, () -> CosmeticDefs.PAL_NAMES[addPal], () -> addPal = (addPal + 1) % CosmeticDefs.PAL_NAMES.length));
                rows.add(new Row("Додати косметику", "Впиши назву, або: Назва = шлях\\до\\файлу.png", null, null, () -> "Додати", this::addCustom));
                rows.add(new Row("Оновити з папки", "wings_*.png і hat_*.png з config/novavisuals/cosmetics", null, null, () -> "Сканувати", () -> {
                    int n = CosmeticDefs.scan();
                    hint = n > 0 ? "Додано: " + n : "Нових файлів немає";
                    build();
                }));
                for (Settings.Custom c : new ArrayList<>(d.customCos))
                    rows.add(new Row("★ " + c.name, CosmeticDefs.TYPE_NAMES[c.type % 3] + (c.png != null && !c.png.isEmpty() ? " · PNG" : " · частинки"), null, null, () -> "Видалити", () -> {
                        CosTex.forget(c.id); CosmeticDefs.remove(c); build();
                    }));
            }
            default -> {
                for (Settings.Marker m : new ArrayList<>(d.markers))
                    rows.add(new Row(m.name, String.format("%.0f %.0f %.0f", m.x, m.y, m.z), null, null, () -> "Видалити",
                            () -> { d.markers.remove(m); Settings.save(); build(); }));
            }
        }
        scroll = 0;
    }

    /** Іконка біля рядка косметики (вибрані крила, капелюх, зброя, анімація, ефект вбивства). */
    private static ResourceLocation rowIcon(String title) {
        Settings.Data d = Settings.d;
        switch (title) {
            case "Крила": return Cosmetics.iconFor(0, d.cosWings);
            case "Капелюх": return Cosmetics.iconFor(1, d.cosHat);
            case "Зброя": return Cosmetics.iconFor(2, d.cosWeapon);
            case "Анімація: Емоція танцю": return Cosmetics.icon("anim_dance");
            case "Анімація: Медитація": return Cosmetics.icon("anim_meditate");
            case "Анімація: Летюче сяйво": return Cosmetics.icon("anim_fly");
            case "Анімація: Сліди": return Cosmetics.icon("anim_trail");
            case "Анімація: AFK": return Cosmetics.icon("anim_afk");
            case "Анімація: Ефект удару": return Cosmetics.icon("anim_hit");
            case "Ефект вбивства": return d.cosKill > 0 ? Cosmetics.icon("kill_" + CosmeticDefs.KILL_IDS[d.cosKill - 1].replace("blood", "blood")) : null;
            default: return null;
        }
    }

    private void fillBox(PoseStack p, int x1, int y1, int x2, int y2, int c) { GuiComponent.fill(p, x1, y1, x2, y2, c); }

    @Override
    public void render(PoseStack p, int mx, int my, float pt) {
        layout();
        if (tab == 4 && netVer != NovaNet.version) { String iv = input.getValue(); int sc = scroll; build(); input.setValue(iv); scroll = sc; }
        boolean f = fade();
        p.pushPose();
        p.scale(s, s, 1f);
        if (!f) fillBox(p, 0, 0, (int) (width / s) + 1, (int) (height / s) + 1, 0x66000000);
        fillBox(p, x0 - 1, y0 - 1, x0 + W + 1, y0 + H + 1, f ? ((0x44 << 24) | (VIOLET & 0xFFFFFF)) : VIOLET);
        fillBox(p, x0, y0, x0 + W, y0 + H, f ? 0x1A000000 : BG);
        if (!f) {
        fillBox(p, x0, y0, x0 + 100, y0 + H, SIDE);
        font.drawShadow(p, "NOVA", x0 + 12, y0 + 12, NEON);
        font.drawShadow(p, "VISUALS", x0 + 12, y0 + 22, SOFT);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y0 + 44 + i * 17;
            if (i == tab) fillBox(p, x0 + 6, ty, x0 + 94, ty + 15, VIOLET);
            font.drawShadow(p, TABS[i], x0 + 14, ty + 4, i == tab ? 0xFFFFFFFF : MUTED);
        }
        font.draw(p, "Right Shift - закрити", x0 + 8, y0 + H - 14, MUTED);
        String ver = "v" + Settings.VERSION;
        font.draw(p, ver, x0 + W - font.width(ver) - 6, y0 + 4, MUTED);
        }

        int cx = x0 + 110, cw = W - 120, top = y0 + 10, bottom = viewBottom();
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = top + i * ROWH - scroll;
            if (ry < top || ry + ROWH - 4 > bottom) continue;
            boolean isSl = SLIDERS.containsKey(r.title());
            if (f && !isSl) continue;
            fillBox(p, cx, ry, cx + cw, ry + ROWH - 4, CARD);
            ResourceLocation ic = rowIcon(r.title());
            int tOff = 0;
            if (ic != null) {
                RenderSystem.setShader(GameRenderer::getPositionTexShader);
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
                RenderSystem.setShaderTexture(0, ic);
                GuiComponent.blit(p, cx + 3, ry + 3, 24, 24, 0f, 0f, 64, 64, 64, 64);
                tOff = 28;
            }
            font.drawShadow(p, r.title(), cx + 8 + tOff, ry + 5, r.desc().startsWith("Онлайн") ? 0xFF55FF99 : r.desc().startsWith("Офлайн") ? 0xFF8A84A3 : 0xFFFFFFFF);
            font.draw(p, font.plainSubstrByWidth(r.desc(), cw - 100 - tOff), cx + 8 + tOff, ry + 17, MUTED);
            if (isSl) {
                float[] rg = SLIDERS.get(r.title());
                float v = get(r.title());
                int sx = cx + cw - 150;
                int hx = sx + (int) ((v - rg[0]) / (rg[1] - rg[0]) * 120);
                fillBox(p, sx, ry + 13, sx + 120, ry + 17, OFF);
                fillBox(p, sx, ry + 13, hx, ry + 17, VIOLET);
                fillBox(p, hx - 3, ry + 9, hx + 3, ry + 21, SOFT);
                font.draw(p, fmt(r.title(), v), sx + 126, ry + 11, SOFT);
            }
            if (r.on() != null && r.toggle() != null) {
                boolean on = r.on().getAsBoolean();
                int tx = cx + cw - 34;
                fillBox(p, tx, ry + 8, tx + 26, ry + 20, on ? VIOLET : OFF);
                fillBox(p, on ? tx + 15 : tx + 1, ry + 9, on ? tx + 25 : tx + 11, ry + 19, on ? SOFT : MUTED);
            }
            if (r.val() != null) {
                int bx = cx + cw - (r.toggle() != null ? 120 : 80);
                fillBox(p, bx, ry + 8, bx + 76, ry + 22, OFF);
                font.draw(p, r.val().get(), bx + 6, ry + 11, SOFT);
            }
        }
        int total = rows.size() * ROWH, view = bottom - top, maxScroll = Math.max(0, total - view);
        if (maxScroll > 0 && !f) {
            int bh = Math.max(20, view * view / total);
            int by = top + (int) ((view - bh) * (scroll / (float) maxScroll));
            fillBox(p, x0 + W - 7, top, x0 + W - 4, top + view, OFF);
            fillBox(p, x0 + W - 7, by, x0 + W - 4, by + bh, NEON);
        }
        if (rows.isEmpty()) font.draw(p, tab == 4 ? "Друзів поки немає" : tab == 3 ? "Маркерів поки немає" : tab == 5 ? "Збережених пресетів немає" : "Порожньо", cx + 8, top + 8, MUTED);

        if (hasInput()) {
            fillBox(p, x0 + 270, y0 + H - 32, x0 + 366, y0 + H - 12, VIOLET);
            font.drawShadow(p, tab == 2 ? "Додати бінд" : tab == 4 ? "Додати друга" : tab == 5 ? "Зберегти пресет" : tab == 10 ? "Додати" : "Маркер тут", x0 + 278, y0 + H - 26, 0xFFFFFFFF);
            if (!hint.isEmpty()) font.draw(p, hint, cx, y0 + H - 44, 0xFFFF6B8B);
        }
        super.render(p, (int) (mx / s), (int) (my / s), pt);
        p.popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        mx /= s; my /= s;
        for (int i = 0; i < TABS.length; i++) {
            int ty = y0 + 44 + i * 17;
            if (mx >= x0 + 6 && mx <= x0 + 94 && my >= ty && my <= ty + 15) { tab = i; hint = ""; if (i == 4) NovaNet.refresh(); build(); return true; }
        }
        int cx = x0 + 110, cw = W - 120, top = y0 + 10, bottom = viewBottom();
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = top + i * ROWH - scroll;
            if (ry < top || ry + ROWH - 4 > bottom) continue;
            if (my < ry || my > ry + ROWH - 4) continue;
            if (SLIDERS.containsKey(r.title()) && mx >= cx + cw - 156 && mx <= cx + cw - 26) { dragId = r.title(); setSlider(mx, cx + cw - 150); return true; }
            int tx = cx + cw - 34;
            if (r.toggle() != null && mx >= tx && mx <= tx + 26) { r.toggle().run(); Settings.save(); return true; }
            if (r.cycle() != null) {
                int bx = cx + cw - (r.toggle() != null ? 120 : 80);
                if (mx >= bx && mx <= bx + 76) {
                    if (tab == 5 && button == 1) { Settings.d.configs.remove(r.title()); Settings.save(); build(); }
                    else if (button == 1 && r.title().startsWith(SITE_REQ)) NovaNet.action("decline", r.title().substring(SITE_REQ.length()));
                    else if (button == 1 && r.title().startsWith("Запит: ")) { Settings.d.pending.remove(r.title().substring(7)); Settings.save(); build(); }
                    else { r.cycle().run(); Settings.save(); }
                    return true;
                }
            }
        }
        if (hasInput() && mx >= x0 + 270 && mx <= x0 + 366 && my >= y0 + H - 32 && my <= y0 + H - 12) { addEntry(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    /** «Назва» або «Назва = шлях до PNG». PNG копіюється в config/novavisuals/cosmetics. */
    private void addCustom() {
        String raw = input.getValue().trim();
        String[] parts = raw.split("=", 2);
        String name = parts[0].trim();
        String path = parts.length > 1 ? parts[1].trim().replaceAll("^\"|\"$", "") : "";
        if (name.isEmpty()) { hint = "Впиши назву косметики"; return; }
        String png = "";
        if (!path.isEmpty()) {
            if (addType == 2) { hint = "Для зброї PNG не потрібен: сяйво частинками"; return; }
            try {
                java.nio.file.Path src = java.nio.file.Path.of(path);
                if (!java.nio.file.Files.isRegularFile(src) || !path.toLowerCase(java.util.Locale.ROOT).endsWith(".png")) { hint = "Не знайшов PNG за цим шляхом"; return; }
                java.nio.file.Path dir = CosmeticDefs.folder();
                java.nio.file.Files.createDirectories(dir);
                java.nio.file.Path dst = dir.resolve((addType == 0 ? "wings_" : "hat_") + name.replaceAll("[^A-Za-z0-9_]", "") + "_" + (System.currentTimeMillis() % 100000) + ".png");
                java.nio.file.Files.copy(src, dst, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                png = dst.toString();
            } catch (Exception e) { hint = "Не вдалося скопіювати файл"; return; }
        }
        int idx = CosmeticDefs.addCustom(name, addType, addPal, png);
        Settings.Data d = Settings.d;
        if (addType == 0) d.cosWings = idx; else if (addType == 1) d.cosHat = idx; else d.cosWeapon = idx;
        hint = "Додано й вибрано: " + name;
        input.setValue("");
        build();
    }

    private void addEntry() {
        String v = input.getValue().trim();
        Minecraft mc = Minecraft.getInstance();
        if (tab == 10) { addCustom(); return; }
        if (tab == 2) {
            if (v.isEmpty()) { hint = "Впиши команду, наприклад /home"; return; }
            pendingCmd = v; listening = true; hint = "Натисни клавішу для бінда (Esc - скасувати)";
            return;
        } else if (tab == 5) {
            if (v.isEmpty()) { hint = "Впиши назву пресета"; return; }
            Settings.saveConfig(v);
        } else if (tab == 4) {
            if (!v.matches("[A-Za-z0-9_]{3,16}")) { hint = "Нік: 3-16 символів, латиниця, цифри, _"; return; }
            if (NovaNet.linked()) {   // друзі через сайт Nova Visuals
                NovaNet.action("add", v, msg -> hint = msg);
                input.setValue("");
                return;
            }
            if (!Settings.d.friends.contains(v)) {
                Settings.d.friends.add(v);
                if (Settings.d.friendReq && mc.player != null)
                    mc.player.chat(Settings.FRIEND_CMDS[Settings.d.friendCmd].replace("{to}", v).replace("{me}", mc.player.getName().getString()));
            }
        } else {
            if (v.isEmpty() || mc.player == null || mc.level == null) { hint = "Впиши назву маркера"; return; }
            Settings.Marker m = new Settings.Marker();
            m.name = v; m.dim = mc.level.dimension().location().toString();
            m.x = mc.player.getX(); m.y = mc.player.getY(); m.z = mc.player.getZ();
            Settings.d.markers.add(m);
        }
        hint = "";
        Settings.save();
        build();
    }

    private void setSlider(double mx, int sx) {
        float[] rg = SLIDERS.get(dragId);
        float t = (float) Math.max(0, Math.min(1, (mx - sx) / 120.0));
        set(dragId, rg[0] + t * (rg[1] - rg[0]));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragId != null) { setSlider(mx / s, x0 + 110 + (W - 120) - 150); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragId != null) { dragId = null; Settings.save(); return true; }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int max = Math.max(0, rows.size() * ROWH - viewH());
        scroll = Math.max(0, Math.min(max, scroll - (int) (delta * 17)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (listening) {
            listening = false;
            if (key != GLFW.GLFW_KEY_ESCAPE) {
                Settings.Bind b = new Settings.Bind();
                b.key = key; b.cmd = pendingCmd;
                Settings.d.binds.add(b);
                Settings.save();
                hint = "";
                build();
            } else hint = "";
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT && !input.isFocused()) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() { Settings.save(); super.onClose(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
