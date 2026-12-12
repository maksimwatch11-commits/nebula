# Nebula Client (Fabric, Minecraft 1.21.11)

Визуальный клиент-мод: сглаженный ClickGUI, HUD-виджеты, косметика, режим Realistic.
Только клиентские функции, без читов.

## Сборка
GitHub Actions (вкладка Actions → Artifacts → nebula-client-jar) или локально `gradle build`.
Нужны Fabric Loader 0.18.4+ и Fabric API для 1.21.11.

## Управление
- **Right Shift**: ClickGUI. **J**: сразу вкладка Cosmetics. **C** (удерживать): зум
- ЛКМ по карточке: включить, ПКМ или «···»: настройки. Слайдеры тянутся мышью
- Строка Keybind в настройках: клик, затем клавиша (Backspace/Delete/ПКМ сбрасывает)
- В левом нижнем углу окна: быстрый выбор цветовой темы

## Модули
Visual: Realistic (лучи солнца, bloom, lens flare, цветокоррекция по времени суток, виньетка,
капли дождя на линзе), Crosshair, Compass, Health Glow, Edge Glow, Fullbright, Zoom
HUD: Watermark, FPS, FPS Graph, Ping, CPS, Coordinates, Speed, Clock, Session, Memory, Combo, Reach,
Keystrokes, Armor Status, Potion HUD, Inventory
Cosmetics: Particle Aura (Wings, Halo, Spiral, Rain, Trail, 8 типов частиц), Custom Hotbar, Status Bars,
Target HUD, Cosmetics Menu (клавиша J)
Movement: Toggle Sprint. Misc: Auto Respawn. Client: Interface (темы, скругление, свечение, затемнение)

Настройки хранятся в `config/nebula.json`.

## Шрифты
Poppins и Fira Sans (Google Fonts, лицензия SIL OFL 1.1) лежат в `assets/nebula/font`.
