# Nebula Client (Fabric, Minecraft 1.21.11)

Визуальный клиент-мод: анимированный ClickGUI, HUD-виджеты, темы и QoL-функции.
Только клиентские функции, без читов: безопасно для большинства серверов.

## Сборка
Нужны JDK 21 и Gradle 9.x (или откройте папку в IntelliJ IDEA, она сама всё настроит).

    gradle build

Готовый мод: `build/libs/nebula-client-1.0.0.jar` → положите в `.minecraft/mods` вместе с Fabric API
(Fabric Loader 0.18.4+). Для запуска из среды разработки: `gradle runClient`.

## Управление
- **Right Shift**: открыть ClickGUI (клавишу можно сменить в Client → Interface)
- ЛКМ по карточке: включить/выключить модуль; ПКМ (или «···»): настройки
- В настройках: слайдеры тянутся мышью, режимы переключаются кликом (ПКМ назад)
- Бинд модуля: строка Keybind → клик → нажать клавишу (Backspace/Delete сбрасывает, ПКМ тоже)
- **C**: удерживать для плавного зума

## Модули
Visual: Crosshair (динамический + hit marker), Compass, Health Glow, Edge Glow, Fullbright, Zoom
HUD: Watermark, FPS, Ping, CPS, Coordinates, Speed, Clock, Session, Keystrokes, Armor Status
(у каждого виджета выбирается угол экрана)
Movement: Toggle Sprint. Misc: Auto Respawn.
Client: акцентные темы (Violet, Ocean, Rose, Emerald, Amber, Rainbow), скругления, прозрачность HUD,
затемнение фона, частицы, toast-уведомления.

Настройки сохраняются в `config/nebula.json`.
