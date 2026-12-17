---
name: "工具箱 (Toolbox)"
description: "A reading-room toolbox: the home is a three-column felt display cabinet of smoked-glass tool plaques on brass planks; the KeepOn tool itself is a night reading desk with dark felt, warm brass light, hairline rules, and state carried by light plus text."
colors:
  felt: "#1E3A32"
  tile: "#223D34"
  paper: "#F6F0E3"
  brass: "#F2B45C"
  muted: "#B7C3B8"
  last-action: "#9DB2A3"
  switch-off: "#7C9084"
  lamp-off: "#5C6E62"
  destructive: "#E08A7A"
typography:
  display:
    fontFamily: "serif"
    fontSize: "46sp"
    fontWeight: 400
    lineHeight: 1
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
  body:
    fontFamily: "sans-serif"
    fontSize: "15sp"
    fontWeight: 400
  body-small:
    fontFamily: "sans-serif"
    fontSize: "13sp"
    fontWeight: 400
  label:
    fontFamily: "sans-serif"
    fontSize: "12sp"
    fontWeight: 400
  caption:
    fontFamily: "sans-serif"
    fontSize: "11sp"
    fontWeight: 400
  mono:
    fontFamily: "monospace"
    fontSize: "10sp"
    fontWeight: 400
rounded:
  control: "3dp"
  surface: "4dp"
  widget-control: "8dp"
  widget: "12dp"
spacing:
  xs: "4dp"
  sm: "6dp"
  md: "8dp"
  lg: "12dp"
  xl: "18dp"
  screen: "20dp"
  touch: "48dp"
  action: "52dp"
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
  light-pool-card:
    backgroundColor: "{colors.felt}"
    textColor: "{colors.paper}"
    rounded: "{rounded.surface}"
    padding: "18dp"
  rule-row:
    backgroundColor: "{colors.felt}"
    textColor: "{colors.paper}"
    rounded: "{rounded.surface}"
    padding: "10dp 12dp"
    height: "58dp"
  widget-button:
    backgroundColor: "{colors.brass}"
    textColor: "{colors.felt}"
    rounded: "{rounded.widget-control}"
    padding: "6dp 10dp"
    size: "12sp"
---

# Design System: 常亮规则 (KeepOn)

## Overview

**Creative North Star: "阅览室台灯 / The Reading Lamp"**

The product is a reading-room toolbox. Its home is a felt display cabinet: three columns of smoked-glass tool plaques stand on brass planks, grouped by category, under the same deep green wool-felt ground that fills every screen. Empty bays stay as quiet glass outlines, so the cabinet reads as a collection with room to grow. Opening a tool enters its desk.

In the 常亮规则 tool, the screen is a night reading desk. Rules are loose leaves laid on dark green wool felt; the one that currently owns the screen is lit by a single warm desk lamp. There is no settings-card grid, no light surface, no stack of filled rectangles competing for attention — the felt stays dark and the information sits directly on it, separated by 1dp brass hairlines and a compact row rhythm. The lamp is not decoration: it is the entire state language. When a rule takes effect, a radial pool of warm brass light falls on its row and on the hero card; when the app leaves the foreground, the light is withdrawn and the felt returns to rest.

The palette is deliberately narrow and lives in one place, `apps/toolbox/src/main/res/values/colors.xml`: deep felt ground, warm paper foreground, brass light and rules, plus a small family of sage tones (muted text, last action, switch off, lamp off) and a soft destructive coral. Restrained density governs the layout — a 46sp serif countdown only when a rule is active, 26sp / 22sp bold sans Chinese titles, 15/13/12/11sp sans supporting text, and 10sp monospace reserved for package names. Controls remain platform-standard: the system Switch, Button and EditText semantics are kept rather than redrawn, so the surface feels native to Android rather than like a web panel pasted onto it.

State is always legible without relying on hue: the lamp dot changes from extinguished sage to brass, and a word (`生效中` / `待命` / `已暂停` / `权限待处理`) sits beside it. The most recent action is printed underneath in pale sage. This is a tool for reading the present condition of a global system setting at a glance, so honesty beats ornament: errors are stated in place, and every secondary line is actual text, not an icon alone.

**Key Characteristics:**
- Dark felt ground, never a light card grid.
- One warm brass lamp: radial light plus a 1dp hairline marks the active rule.
- State by light *and* text — color is never the sole carrier.
- Hairline rules, compact 58dp rows, 48dp minimum touch targets.
- Serif countdown digits, bold sans Chinese titles and body, monospace only for package names.
- Platform Switch / Button / EditText semantics; zero third-party UI libraries.

## Colors

The palette reads like a lamp on felt: one warm accent doing the work of light, a dark green ground, a warm paper foreground, and a family of sage tones that recede into shadow.

### Primary

- **Lamp Brass** (#F2B45C): The light itself — the active lamp dot, the hero countdown numeral, the active rule's duration, the filled primary button, the switch thumb when checked, and every hairline rule on the felt. It is the only accent; its warmth is what makes the desk feel lit.

### Neutral

- **Night-Reading Felt** (#1E3A32): The ground. Window background, root container, list rows, widget body, and the text color on the brass button. A near-black green that stays readable under the lamp rather than a flat black.
- **Warm Paper** (#F6F0E3): Foreground for titles, the hero app name, rule labels when lit, durations when idle, and chip text when unselected. Slightly warm so it reads as paper under lamplight, not as pure white.
- **Dim Sage** (#B7C3B8): Text in shadow — status line, section label, base-timeout line, package names, idle rule labels, widget subtitle. The workhorse secondary tone.
- **Pale Sage** (#9DB2A3): The `最近：` last-action line. A step brighter than Dim Sage so the timestamp reads as record rather than chrome.
- **Slate Sage** (#7C9084): The unchecked switch track, paired with a Dim Sage thumb. Off controls stay legible (≥3:1 against Night-Reading Felt) without asking for attention; checked switches switch to a brass thumb and track.
- **Extinguished Sage** (#5C6E62): The lamp dot when nothing is engaged. The lit/unlit pair is Extinguished Sage → Lamp Brass.

### Semantic

- **Faded Coral** (#E08A7A): The single destructive affordance — the `删除` text in an expanded rule. Never used for state, only for irreversible action.

### Named Rules

**The One Lamp Rule.** Only one thing is lit at a time: the active rule row and the hero card share the same pool because they describe the same condition. Brass is light and line work, never a surface fill for cards.

**The Light-And-Text Rule.** State is carried by light *plus* a word. The lamp dot, the radial pool, and a status phrase (`生效中` / `待命` / `已暂停`) always move together; never remove the text and expect color to do the job.

**The Hairline Rule.** Brass rules are 1dp (dividers, card strokes, widget border). A hairline is a line drawn on felt, not the edge of a filled card — never thicken it to make a boundary louder.

## Typography

The target Xiaomi / HyperOS device does not render a separate serif face for Chinese glyphs: system `serif` falls back to the same sans for CJK, while digits and Latin still get serif forms. The system therefore stops pretending: Chinese titles and durations use system sans, and serif is reserved for the active countdown digits where it actually renders.

**Display Font:** system serif (`Typeface.create("serif", …)`) for active countdown digits only.
**Title Font:** bold system sans (`Typeface.DEFAULT_BOLD`) for Chinese screen titles, hero titles, card titles.
**Body Font:** system sans (`Typeface.DEFAULT`).
**Label/Mono Font:** `Typeface.MONOSPACE` (system monospace) — package names and the hero package line when active only.

**Character:** The serif countdown is the single printed numeral on the desk and appears only while a rule is lit; bold sans titles carry authority through weight and size rather than relying on a CJK serif that does not ship on device. Sans keeps controls plain and native; monospace makes a package name look like the identifier it is, never like prose.

### Hierarchy

- **Display** (400, 46sp, line-height 1, serif): The active hero countdown `30:00` / `∞`, in brass serif. The largest element on screen, and only present when a rule is lit.
- **Idle/Paused hero value** (400, 22sp, sans): `默认 30 秒` / `默认 5 分钟` in Paper; never brass, never 46sp.
- **Headline** (700, 26sp, bold sans): Screen title `正在留灯`, Paper.
- **Title** (700, 22sp, bold sans): Hero card title, Paper; switches from `等待应用` to the active app label.
- **Numeric** (400, 16sp, sans): Rule duration `30 分钟` — Paper when idle, Brass when lit.
- **Body** (400–700, 15sp): Rule label (bold), `＋ 添加应用` (bold). System sans.
- **Body Small** (400, 13sp): `离开后恢复 30 秒 （点击修改）` footer line. System sans.
- **Label** (400–700, 12sp): Status line, `← 工具箱` back link (bold Brass) and duration-edit chips (chips bold). System sans, no letter-spacing trickery.
- **Caption** (400, 11sp): Top-row tool label `常亮规则`, section heading `规则`, hero package line, last-action line, widget subtitle. System sans.
- **Mono** (400, 10sp): Rule package name, and the hero package line when active. `Typeface.MONOSPACE`, single line, ellipsized at the end.

### Named Rules

**The Package-in-Mono Rule.** Monospace is only for package names — the 10sp rule-row package and the hero package line when a rule is engaged. App labels, durations, and status phrases never use it.

**The System-Scale Rule.** Every size is an sp role, never a fixed pixel. At 1.3× font scale the package line ellipsizes (`com.huoideas.spea…`) and the row still holds: never cap the scale or shrink text to keep a string visible.

## Layout

A single vertical `LinearLayout` fills the screen edge-to-edge. Root padding is 20dp on each side, 8dp at the top and 16dp at the bottom, plus the system window insets added on top — the lamp never sits under the status bar or navigation bar. The stack, top to bottom: a 48dp top row with the 12sp bold Brass `← 工具箱` back control (contentDescription `返回工具箱`) on the left and the 11sp Dim Sage `常亮规则` tool label on the right; the 26sp title; a 48dp-minimum status row with a 12dp lamp dot and an 8dp gap; a single-line last-action caption with 14dp bottom padding; the hero light-pool card (18dp / 18dp / 18dp / 20dp inner padding, 12dp bottom margin) whose 46sp brass serif countdown lights only for an active rule (idle and paused drop to 22sp Paper sans `默认 30 秒`); the `规则` caption; the rule `ListView` with 1dp brass dividers and a 6dp top margin; a 1dp brass hairline; the 48dp-minimum base-timeout row (8dp vertical padding); and a full-width 52dp brass button with a 6dp top margin.

The rule list and the empty-state view share `layout_weight = 1`, so the footer stays pinned at the bottom while the list absorbs the remaining height. The KeepOn desk is a compact, single-column density: 58dp rows, 36dp app icons, 10dp / 12dp row padding, 12dp between an icon and its label, 8dp before a switch. There is no grid or multi-column card layout on the tool page; the toolbox home has its own three-column cabinet rhythm, described under Toolbox Shelf. The two duration-chip rows wrap within the expanded panel at 6dp chip gaps and 48dp chip minimums.

Other surfaces inherit the same rhythm: the home widget is a 180×72dp minimum, 3×1 target cells, horizontally resizable, with 12dp padding and 10dp between lamp and text. The add-app picker and permission dialogs are platform `AlertDialog`s — 18dp / 10dp padding on the search box, a responsive list height (38% of screen height, clamped to 150–360dp), 52dp rows with 32dp real app icons, and a centered `没有找到匹配的应用` hint when search has no results — not custom sheets.

## Elevation & Depth

On the KeepOn desk there are no shadows: no `elevation`, no shadow drawables, no drop-shadow CSS. Depth is built from tonal layering and light: the #1E3A32 felt ground, a radial brass pool painted over it, and a 1dp brass stroke that reads as a pencilled rule on the desk. The lit pool is defined by its center at (0.12, 0.40), a 300dp radius, and three brass stops — active `0x4DF2B45C → 0x14F2B45C → 0x00F2B45C`, idle `0x26F2B45C → 0x0AF2B45C → 0x00F2B45C`; its stroke goes from `0x2BF2B45C` at rest to `0x99F2B45C` when lit.

The toolbox home is the deliberate exception. It is a physical cabinet, so its smoked-glass plaques carry a soft elevation shadow, a specular diagonal, an inner bottom shadow and a brass bevel; the brass plank carries its own short cast shadow. This depth is structural, not decorative lift: it makes the glass read as glass and the tools as objects sitting on a shelf. The KeepOn desk stays flat.

When state changes, the light does not blink: two pools crossfade over 200ms with a `TransitionDrawable` (`isCrossFadeEnabled = true`). If the system reports `ANIMATOR_DURATION_SCALE == 0`, the transition is skipped and the pool swaps instantly. That is the only motion in the interface.

### Named Rules

**The No-Shadow Rule.** On the KeepOn desk, nothing casts a shadow. A card is not raised; it is a region of felt with a hairline and, when active, a pool of light. Never introduce elevation to show importance there. The toolbox home is the one exception: glass plaques and the brass plank may use the soft, offset shadows that make the cabinet physically legible.

**The Gentle-Light Rule.** The lamp moves between rows in 200ms, never instantly and never with a bounce. Respect the reduce-motion gate: when the system disables animations, set the pool directly and move on.

## Shapes

The form language is restrained and rectangular: 3dp corners on the brass button and duration chips, 4dp on the light-pool card and rule rows, 8dp on the widget toggle and home glass plaques, 12dp on the widget container. Dividers and strokes are exactly 1dp. Status lamps are 12dp circles; app icons are 36dp squares; the desk itself has no outer radius. Corners are soft enough to feel handled, tight enough to keep the page looking like ruled paper rather than a stack of pills.

### Named Rules

**The Hairline-Over-Card Rule.** Prefer a 1dp brass line on felt to a filled card. The hero and rule rows use the same hairline language; only the widget, which lives on the launcher, gets a 12dp rounded container.

## Components

Controls keep their platform identity — a `Switch` is a Switch, a `Button` is a Button, an `EditText` is an EditText. Their *finish* is the felt world; their behavior is Android's. Every tappable row, toggle, chip and footer meets the 48dp minimum.

### Buttons

- **Shape:** 3dp corners, full-width, 52dp tall (authored as a `GradientDrawable`, not a Material button).
- **Primary:** Solid Lamp Brass (#F2B45C) with a 20dp plus icon (`ic_add`) and 15sp bold Night-Reading Felt text, 8dp after the icon.
- **Hover / Focus / Press:** Presence and focus use a paper focus ring; press deepens the brass slightly. No shadow, no lift, no movement.
- **Secondary / Ghost:** None. The only other action is the `删除` text chip in Faded Coral.

### Chips

- **Style:** 3dp corners, 48dp tall, 12sp bold. Unselected is translucent brass (`#12F2B45C`) with a `0x66F2B45C` hairline and paper text; selected is solid brass with felt text. 6dp between chips.
- **State:** Single-select; choosing a duration collapses the panel immediately and writes the rule. `永不` and `删除` share the same geometry; `删除` uses Faded Coral.

### Cards / Containers

- **Corner Style:** 4dp, shared by the hero card and rule rows.
- **Background:** Felt with the radial brass pool; the hairline stroke is `0x2BF2B45C` at rest and `0x99F2B45C` when lit.
- **Shadow Strategy:** None — see Elevation & Depth.
- **Border:** 1dp brass hairline; dividers in the list are 1dp `0x18F2B45C`.
- **Internal Padding:** 18dp around the hero, 10dp / 12dp around a rule row, 4dp / 12dp around an expanded duration panel.

### Inputs / Fields

- **Style:** Platform `EditText` for the add-app search (`hint = 搜索应用`, single line, contentDescription `搜索应用`) inside an `AlertDialog`; no custom stroke or radius. Picker rows use real 32dp app icons beside 15sp bold Paper labels; no-results copy is centered Dim Sage.
- **Focus:** System caret and focus handling; the picker opens with the keyboard hidden and uses `SOFT_INPUT_ADJUST_RESIZE` so search does not cover the list. Platform `Switch` uses separate `ColorStateList`s: checked thumb and track are brass; unchecked thumb is Dim Sage (#B7C3B8) on a Slate Sage track (#7C9084), keeping the off control at ≥3:1 against felt.
- **Error / Disabled:** No bespoke field error state; permission and service problems are stated in the status line instead.

### Navigation

- There is no in-app tab bar or toolbar. `ToolboxActivity` is the launcher root; tapping a shelf tile starts the tool's activity (`KeepOnActivity`) and system Back returns to the shelf. The tool page also carries a persistent 48dp `← 工具箱` back control in its top row (with the `常亮规则` label on the right), so return is visible without relying on the system gesture. Secondary paths are platform `AlertDialog`s and the launcher/home surfaces. The status line, base-timeout line and widget title are tappable, each with platform touch feedback.

### Status & Last-Action Lines

- A 12dp lamp dot (Extinguished Sage off / Lamp Brass on) followed by 12sp Dim Sage text at an 8dp gap, on a 48dp-minimum row. The phrase is authoritative: `生效中 · <label> · <duration>`, `待命 · 后台服务运行中`, `已暂停 · 点通知栏或小组件恢复`, `权限待处理 · 点这里检查`, `后台服务未运行 · 点这里查看设置`. One 11sp Pale Sage line below records `最近：<timestamp> <action>`, ellipsized to a single line.

### Toolbox Shelf (home)

- **Structure:** `ToolboxActivity` is the launcher. The felt ground carries a top-center warm glow and a soft vignette. Header: 30sp bold sans `工具箱` in Paper, an 11sp Dim Sage subtitle `阅览室工具架 · 三列玻璃展柜` with 0.06 letter-spacing, and a 1dp `#38F2B45C` brass hairline below.
- **Category label:** a small brass-edged plaque, 10sp bold Brass label with 0.14 letter-spacing, 8dp × 4dp padding, 2dp corners, `#1F0C1814` fill and a 1dp `#66F2B45C` stroke; a 1dp `#2EF2B45C` rule stretches to the right edge with a 10dp gap.
- **Shelf row:** fixed three equal columns with 12dp gutters, never a two-column or adaptive grid. A tool sits in a smoked-glass plaque: 8dp corners, a 1dp brass bevel, translucent glass from `#7A3A5C50` at the top-left to `#CC0D1D18` at the bottom, a radial top-left sheen, an inner bottom shadow, a diagonal specular gloss and a faint bottom reflection. The plaque carries a 5dp soft elevation shadow and a minimum 146dp height; tiles in a row share the tallest height, and the status stays pinned to the bottom through a flexible spacer.
- **Tool content:** a 48dp glass dome (radial smoked-glass fill, 1dp brass rim, white specular arc) holding the 32dp hanging-lamp icon; a centered 15sp bold Paper title; a centered 9.5sp Dim Sage summary capped at two lines; a 1dp `#30F2B45C` divider; then a centered status row of a 5dp lamp dot and 9sp status text. The dot is Brass when lit and `#5C6E62` otherwise; the status text is Brass when lit, Dim Sage at rest.
- **Bays:** a single tool is centered in the middle column with an empty glass bay on each side; two tools fill the first two bays; a third fills the row. An empty bay is a quieter ghost plaque (`#2429463C → #4D0D1D18`) with a centered 9sp `#66B7C3B8` caption `待上架`.
- **Plank:** directly under every row, an 18dp 3D ledge: a 2dp-cornered brass-wood gradient (`#F0CA8A → #D69B4E → #9A642B → #4D3218`), a 1dp warm top highlight, darker end caps, and a short `#66000000 → transparent` cast shadow beneath. The plank spans the full content width.
- **Press:** the plaque ripple is `#30F2B45C`; pressing scales the plaque to 0.97 over 70ms and releases to 1.0 over 120ms. No bounce.
- **Footer:** a centered 10sp `#9DB2A3` line `工具按类别上架 · 新工具会出现在这里` after the last shelf.
- Empty categories are never rendered; when no tools are registered, show one centered Dim Sage line `书架还是空的`.

### Home Widget

- Felt container, 1dp `#7AF2B45C` border, 12dp corners, 12dp padding, 180×72dp minimum. 12dp lamp dot, 16sp bold paper title, 11sp muted subtitle, and a 48dp-minimum brass toggle (8dp corners, 12sp bold felt text) showing `暂停` / `恢复`. Title opens the app; toggle pauses or resumes.

### Notification Action

- Low-priority ongoing notification: the white `ic_stat` hanging-lamp silhouette (same cord + shade + bulb geometry as the tool icon) as the small icon, `常亮规则运行中` title, one line of status text, and a single `暂停` / `恢复` action with the white pause/play vector. No badge, no sound, no second action.

### Signature Component: The Light Pool

- The active rule row and the hero card share one radial brass pool with the same center, radius and hairline. Moving between rules is a 200ms crossfade; the light is the only animation in the app. The lit element also changes its text — paper → brass duration, `等待应用` → the app label, sans → mono package line — so the pool is never the sole signal.

## Do's and Don'ts

### Do:
- **Do** keep the felt ground (#1E3A32) across the whole screen; put information directly on it, divided by 1dp brass hairlines.
- **Do** pair every lit state with a text phrase and the lamp dot — light plus text, never color alone.
- **Do** use 46sp serif for the active countdown digits only, bold sans for Chinese titles (26sp / 22sp / 30sp home), system sans for control text and durations, and `Typeface.MONOSPACE` only for package names. Idle or paused hero values drop to 22sp Paper sans and never claim brass.
- **Do** let the home cabinet stay translucent and directional: light comes from the top-left, the glass catches it on its upper edge, and the plank casts downward. A flat opaque tile is not the same object.
- **Do** give custom clickable containers button role (`asButton()`), set contentDescription on icon-only or context-dependent actions (rule switches, back, add), mark decorative icons `importantForAccessibility = NO`, and keep status live regions polite.
- **Do** keep every tappable element at 48dp minimum and let sp sizes follow the system font scale; ellipsize long package names on one line.
- **Do** crossfade light changes in 200ms and skip the animation when `ANIMATOR_DURATION_SCALE == 0`.
- **Do** use platform `Switch`, `Button`, `EditText` and `AlertDialog` semantics — the world changes their finish, not their behavior.
- **Do** share appearance primitives (`dp`, `text`, `dotDrawable`, `roundedMask`, `roundedOutline`, `reduceMotion`, `sideInset`, `applyEdgeToEdge`) from `ToolboxTheme.kt`, and read colors through `color(R.color.…)`; both screens keep one visual vocabulary instead of duplicating helpers.

### Don't:
- **Don't** build a light settings-card grid, a multi-column dashboard, or filled white surfaces on the KeepOn desk; the felt stays dark. The toolbox home is the one structured surface: its fixed three-column cabinet uses smoked-glass plaques on brass planks, never white cards.
- **Don't** add drop shadows, lift, bounce, or hover scale to the KeepOn desk. Depth there comes from a radial pool and a hairline; the home cabinet may use the glass plaque's soft elevation, specular sheen and the plank's short cast shadow to make the shelf read as a physical object.
- **Don't** use brass as a surface fill or thicken a hairline; brass is light and 1dp line work.
- **Don't** let color carry state by itself — no brass dot without a word, no lit row without a changed duration.
- **Don't** invent custom controls, web tokens, or third-party UI libraries; size everything in dp/sp and take every color from the token palette in `values/colors.xml` (no hex literals in Kotlin).
- **Don't** fix a font size in pixels or cap the system scale to preserve a layout.
