---
name: "工具箱 (Toolbox)"
description: "A reading-room toolbox: the home is a felt display cabinet of smoked-glass tool plaques on brass planks; the KeepOn tool is a night reading desk lit by one warm lamp. One palette, one scale, one motion contract."
colors:
  felt: "#1E3A32"
  felt_deep: "#12261F"
  felt_high: "#24443A"
  tile: "#223D34"
  glass_ink: "#0D1D18"
  paper: "#F6F0E3"
  muted: "#B7C3B8"
  last_action: "#9DB2A3"
  switch_off: "#7C9084"
  lamp_off: "#5C6E62"
  brass: "#F2B45C"
  brass_light: "#F0CA8A"
  brass_mid: "#D69B4E"
  brass_deep: "#9A642B"
  brass_shadow: "#4D3218"
  destructive: "#E08A7A"
typography:
  display:
    fontFamily: "serif"
    fontSize: "46sp"
    fontWeight: 400
    lineHeight: 1
  masthead:
    fontFamily: "sans-serif"
    fontSize: "34sp"
    fontWeight: 700
  headline:
    fontFamily: "sans-serif"
    fontSize: "26sp"
    fontWeight: 700
  title:
    fontFamily: "sans-serif"
    fontSize: "22sp"
    fontWeight: 700
  numeric:
    fontFamily: "sans-serif"
    fontSize: "16sp"
    fontWeight: 400
  plaque:
    fontFamily: "sans-serif"
    fontSize: "15sp"
    fontWeight: 700
  body:
    fontFamily: "sans-serif"
    fontSize: "14sp"
    fontWeight: 400
  small:
    fontFamily: "sans-serif"
    fontSize: "12sp"
    fontWeight: 400
  caption:
    fontFamily: "sans-serif"
    fontSize: "11sp"
    fontWeight: 400
  micro:
    fontFamily: "sans-serif"
    fontSize: "10sp"
    fontWeight: 700
  mono:
    fontFamily: "monospace"
    fontSize: "10sp"
    fontWeight: 400
rounded:
  control: "3dp"
  plaque: "10dp"
  panel: "12dp"
  pill: "999dp"
spacing:
  hair: "1dp"
  x1: "4dp"
  x2: "8dp"
  x3: "12dp"
  x4: "16dp"
  x5: "20dp"
  x6: "24dp"
  x8: "32dp"
  touch: "48dp"
motion:
  press: "80ms"
  release: "140ms"
  lamp: "220ms"
  enter: "320ms"
  stagger: "55ms"
components:
  button-primary:
    backgroundColor: "{colors.brass}"
    textColor: "{colors.felt}"
    rounded: "{rounded.control}"
    padding: "0 12dp"
    size: "15sp"
    height: "52dp"
    width: "100%"
  chip:
    backgroundColor: "#12F2B45C"
    textColor: "{colors.paper}"
    rounded: "{rounded.control}"
    padding: "0 8dp"
    size: "12sp"
    height: "48dp"
  chip-selected:
    backgroundColor: "{colors.brass}"
    textColor: "{colors.felt}"
    rounded: "{rounded.control}"
    padding: "0 8dp"
    size: "12sp"
    height: "48dp"
  hero-card:
    backgroundColor: "{colors.felt}"
    textColor: "{colors.paper}"
    rounded: "{rounded.panel}"
    padding: "20dp"
  rule-row:
    backgroundColor: "{colors.felt}"
    textColor: "{colors.paper}"
    rounded: "{rounded.panel}"
    padding: "10dp 12dp"
    height: "58dp"
  glass-plaque:
    backgroundColor: "#8C24443A"
    textColor: "{colors.paper}"
    rounded: "{rounded.plaque}"
    padding: "12dp"
  back-pill:
    backgroundColor: "#14F2B45C"
    textColor: "{colors.brass}"
    rounded: "{rounded.pill}"
    padding: "0 14dp"
    height: "48dp"
  widget-button:
    backgroundColor: "{colors.brass}"
    textColor: "{colors.felt}"
    rounded: "8dp"
    padding: "6dp 10dp"
    size: "12sp"
---

# Design System: 工具箱 (Toolbox)

## Overview

**Creative North Star: "阅览室台灯 / The Reading Lamp"**

Two rooms share one lamp. The home is a **display cabinet**: a three-column smoked-glass rack of tool plaques standing on brass planks in a woven deep-green felt reading room. A tool opens into its **desk**: dark felt, one warm pool of light from a single lamp, brass hairlines, paper-white type.

The visual upgrade over the first pass:

- **Material over rectangles.** Home surfaces are hand-drawn Canvas drawables (`ToolboxMaterials.kt`): woven felt ground, a brass plank with lit top face + dark front face + cast shadow, smoked glass plaques with bevel, specular band, inner shadow and four brass corner brackets, and glass domes with a bell highlight.
- **Layered light.** The KeepOn hero card carries a soft three-layer lamp cone over its radial pool; the cone only brightens when a rule is actually lit. Rules stay flat except for their own light pool.
- **Editorial rhythm.** Every screen opens with a tracked brass eyebrow, a bold masthead, a status pill or back pill, and a brass rule — then content, then a hairlined footer. Numbers are set in monospace or serif where they carry data.

Everything lives in **one palette** (`values/colors.xml`, mirrored to Canvas code by `Pigment`), **one scale file** (`ToolboxTheme.kt`), and **two screens** (`ToolboxActivity`, `KeepOnActivity`). No images, no third-party libraries.

## Design Tokens

### Color — `values/colors.xml` + `Pigment`

| Role | Token | Hex | Use |
|---|---|---|---|
| Ground | `felt` | `#1E3A32` | Root background, rule rows, widget body |
| Deep ground | `felt_deep` | `#12261F` | Backdrop ends, inset panels, engraved plaques |
| Raised felt | `felt_high` | `#24443A` | Glass plaque top-left fill |
| Tile | `tile` | `#223D34` | Quiet glass tint |
| Glass ink | `glass_ink` | `#0D1D18` | Glass bottom fade, plank shadow base |
| Foreground | `paper` | `#F6F0E3` | Titles, idle values |
| Secondary | `muted` | `#B7C3B8` | Support text, labels, packages |
| Tertiary | `last_action` | `#9DB2A3` | Recent-action line, footer |
| Off controls | `switch_off` `#7C9084`, `lamp_off` `#5C6E62` | | Unchecked track / extinguished lamp |
| Accent light | `brass` | `#F2B45C` | Light, hairlines, active numbers, primary fill |
| Accent ramp | `brass_light` `#F0CA8A`, `brass_mid` `#D69B4E`, `brass_deep` `#9A642B`, `brass_shadow` `#4D3218` | | Plank, dome rim, button, cone |
| Destructive | `destructive` | `#E08A7A` | Delete action only |

View code reads `color(R.color.…)`; Canvas drawables read `Pigment.*` (loaded once per Activity). No hex literals in Kotlin or XML beyond the palette file.

### Spacing — `Space` (dp)

`hair 1` · `x1 4` · `x2 8` · `x3 12` · `x4 16` · `x5 20` · `x6 24` · `x8 32` · `touch 48`.

Screen side inset is `sideInset(base)` — 20dp on phones, widened symmetrically so content never exceeds 560dp on large screens. Touch targets are never below 48dp.

### Typography — `Type` (sp)

- **Display** `46` serif — active countdown digits only (`30:00` / `∞`).
- **Masthead** `34` bold — home title `工具箱`.
- **Headline** `26` bold — tool title `正在留灯`.
- **Title** `22` bold — hero app name / idle `默认 30 秒`.
- **Numeric** `16` — rule duration.
- **Plaque** `15` bold — tool card title, rule label.
- **Body** `14` — empty states.
- **Small** `12` — subtitles, status line, chips, expand carets.
- **Caption** `11` — package-adjacent meta, status, footer, eyebrow (bold, tracked).
- **Micro** `10` bold / mono — section index, `规则` eyebrow, package names.

Chinese never uses serif (the Xiaomi device falls back to sans for CJK); serif is kept for Latin digits where it renders. Monospace is reserved for package names and index numerals.

### Shape — `Corner`

`control 3` (chips, primary button) · `plaque 10` (glass plaques, ghost bays, icon frames) · `panel 12` (hero card, rule rows, drawers) · `pill 999` (status pill, back pill). Hairlines and dividers are exactly 1dp.

### Motion — `Motion`

`press 80ms` · `release 140ms` · `lamp 220ms` · `enter 320ms` · `stagger 55ms`.

- **Press:** custom tappable surfaces scale to 0.94–0.97 on touch-down and spring back on release; ripple remains for tiles.
- **Enter:** blocks rise 8dp and fade in over 320ms with a decelerating curve, staggered 55ms per block; tool pages fade masthead/hero only.
- **Lamp:** crossing between light/no-light crossfades over 220ms (`TransitionDrawable`), never blinks or bounces.
- **Reduce motion:** every helper checks `reduceMotion()`, which reads the **system** `Settings.Global.ANIMATOR_DURATION_SCALE`. This is not an app setting — it is Android's "Remove animations" accessibility/developer option. When it is 0, press scaling and entrance animation are skipped and light pools swap instantly instead of crossfading. We read it instead of inventing a settings toggle because that is the OS contract for respecting users who disable motion.

## Materials (Canvas drawables)

| Drawable | Where | Description |
|---|---|---|
| `ReadingRoomBackdropDrawable` | Home root | Vertical felt gradient, woven bitmap tile (6dp repeat), warm glow from top-center, soft vignette. |
| `ShelfPlankDrawable` | Under each shelf row | Lit brass top face, dark front face, brass inlay line, darkened ends, cast shadow below. |
| `GlassPlaqueDrawable` | Tool tiles (strong) | Smoked-glass gradient, radial sheen, brass bevel rim, inner bottom shadow, diagonal specular band, top/left reflections, brass bottom bounce, four brass corner brackets. |
| `GhostPlaqueDrawable` | Empty bays | Faint misted fill and a dashed brass hairline outline. |
| `GlassDomeDrawable` | Tool dome, hero icon frame, rule icon frames | Smoked radial dome, brass rim, white arc highlight, warm bottom glint. |
| `LampConeDrawable` | Hero card (`KeepOnActivity`) | Three nested soft cones + top radial glow; brighter when a rule is lit. |
| `BrassButtonDrawable` | Primary `＋ 添加应用` | Vertical brass gradient, top highlight, bottom shade, side vignette stroke. |

The KeepOn light pool remains a `GradientDrawable` radial (brass stops, center `0.12, 0.40`, 300dp radius, hairline stroke) layered with `LampConeDrawable` on the hero card via `LayerDrawable`.

## Layout

### Home — `ToolboxActivity`

1. **Masthead:** tracked brass eyebrow `READING ROOM` → 34sp `工具箱` → 12sp subtitle → **status pill** (dot + `在架 N 件 · 全部待命 / <tool>常亮中 / 监控已暂停`, live region) → brass rule (dot + fading hairline). Top padding 24dp, blocks staggered on entry.
2. **Category header:** mono index `01` → engraved brass plaque (10sp tracked, deep-fill, brass stroke) → hairline → mono count on the right.
3. **Shelf row:** fixed three equal columns, 12dp gutters, exact-equal-height measurement (min 178dp) with a flexible spacer pinning status to the bottom. Tiles carry glass plaque + ripple + press scale. A single tool sits in the middle column with ghost bays either side; two fill the first two columns.
4. **Plank:** 24dp brass plank under every row.
5. **Footer:** hairline, 11sp `新工具加一条目录即可上架`, tracked mono `READING ROOM · TOOLBOX`.

### Tool — `KeepOnActivity`

1. **Top row:** glass **back pill** (`← 工具箱`, 48dp) on the left, tracked `常亮规则` on the right.
2. **Headline** `正在留灯` 26sp.
3. **Status row:** 12dp lamp dot + tappable 12sp status phrase (live region), 48dp min; 11sp `最近：…` line beneath.
4. **Hero card:** 20dp padding, 12dp corners, light pool + lamp cone. Top row: title (22sp) + package/sentence (11sp, mono only when active) on the left; 64dp glass dome with the active app icon on the right (hidden when idle). Bottom: 22sp Paper value idle, or 46sp serif brass countdown when lit.
5. **Rules:** `规则` eyebrow + hairline; 40dp glass icon frame + label/package + duration + caret + switch per row; hovering rows share the light pool (crossfade), and an expanded row opens an inset drawer (`felt_deep` fill, brass hairline, 3dp corners) with two rows of 48dp duration chips and a coral `删除` action guarded by an `AlertDialog`.
6. **Footer:** hairline, 48dp `离开后恢复 30 秒 （点击修改）`, 52dp full-width brass gradient `＋ 添加应用` with press scale.

### 服务与通知生命周期

`WatchService` 只在「至少一条规则开启 + 未暂停 + 权限齐全」时运行，它的常驻通知随服务出现和消失。关闭最后一条规则（或删除全部规则、暂停监控）会恢复默认息屏并撤掉通知；重新开启任一规则后服务自动恢复。通知不可划掉是 Android 对前台服务的约束，不是应用自设的开关。

### Widget & PickerFelt container (`felt` fill, 1dp `brass_rim`, 12dp corners, 12dp padding, 180×72dp minimum) with 12dp lamp dot, 16sp bold title, 11sp subtitle, 48dp brass toggle (`暂停`/`恢复`, content descriptions set). The add-app picker is a platform `AlertDialog` with a platform `EditText` search, responsive list height, 32dp real icons, keyboard hidden on open, and an empty-state hint.

## Accessibility Contract

- State is carried by **light + word**: lamp dot / pool color never changes alone.
- Custom clickable containers call `asButton()`; context-dependent actions (rule switches, back pill, add button, widget toggle/lamp) carry `contentDescription`; decorative icons and brackets are `IMPORTANT_FOR_ACCESSIBILITY_NO`.
- Status phrase, tile status, pill and widget lamp use polite live regions.
- Minimum touch target 48dp everywhere; text scales with system font scale (verified to 2.0×; wrapping is allowed, no font clamping).
- Contrast: body/muted text ≥4.5:1 on felt in both screens; ghost bay caption lifted to `muted` at 80% alpha (≥4.5:1); off switch track `switch_off` ≥3:1.
- `reduceMotion()` respected by press, enter, and lamp animations.

## Do's and Don'ts

### Do
- Read colors only from `colors.xml` (`color(R.color.…)` in Views, `Pigment.*` in drawables); sizes from `Space` / `Type` / `Corner` / `Motion`.
- Keep light directional from the top-left; glass catches it on the top edge, planks cast down.
- Keep the home cabinet three fixed columns; keep the desk single-column.
- Let state change the *text* as well as the light (`待命` → `生效中 · …`).
- Run `Pigment.load(this)` at the top of each Activity before building views.

### Don't
- Don't add hex literals in Kotlin or layout XML; add a token instead.
- Don't introduce white cards, light surfaces, drop-shadow cards, or a second accent hue.
- Don't add an in-app "reduce animation" switch; respect the system setting.
- Don't thicken hairlines or use brass as a large opaque fill on the desk.
- Don't fix text in px or clamp font scale to preserve a layout; ellipsize or wrap.
- Don't add third-party UI libraries or bitmap assets.
