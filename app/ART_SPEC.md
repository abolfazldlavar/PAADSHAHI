# PAADSHAHI — Unified Realistic Pixel-Art Specification (`ART_SPEC.md`)

This document establishes the unified art direction, material language, resolution ratios, lighting rules, and asset validation standards for **PAADSHAHI** (پادشاهی). All new and updated terrain, architecture, NPC, wildlife, and atmospheric assets conform to this specification while preserving authentic, high-detail isometric pixel art (never 3D, low-poly, cartoon, or blurry-upscaled visuals).

---

## 1. Core Projection, Scale & Resolution

- **Projection**: Dimetric 2:1 isometric projection (`TILE_W = 64`, `TILE_H = 32` logical units) with full 360° camera rotation support (`rotSteps` / smooth yaw).
- **Logical-to-Supersampled Sprite Canvas**:
  - Terrain tiles & props: `64 × 58` logical units (6× supersampled = `384 × 348` px), anchored around tile center `(32, 34)`.
  - Buildings & fortifications: `68 × 76` logical units (6× supersampled = `408 × 456` px), grounded at `(34, 52)` with soft NW→SE contact AO shadow.
  - Units & NPCs: `32 × 36` logical units (8× supersampled = `256 × 288` px).
  - Wildlife: `24 × 24` logical units (8× supersampled = `192 × 192` px).
  - Stumps: `48 × 36` logical units (4× supersampled = `192 × 144` px).
- **Scaling & Crispness (`FilterQuality`)**:
  - At close/standard gameplay zoom (`zoom >= 0.85f`): `FilterQuality.None` (crisp nearest-neighbor pixel fidelity, zero blurring).
  - At distant strategic zoom (`zoom < 0.85f`): `FilterQuality.Low` (minimal mip/bilinear anti-shimmering for dense pixel noise).

---

## 2. Lighting, Shadows & Color Grading

- **Primary Key Light**: Directional **Northwest (NW) sunlight**.
  - NW / front-left faces receive warm sunlit highlights (`+12% to +24%` luminance with warm cream shift).
  - SE / front-right faces receive cool ambient shadow (`blendColors(..., #3E4859, 0.14–0.22)`).
  - Ambient Occlusion (AO): Ground contact ellipse offset slightly SE (`rx * 0.14`, `ry * 0.12`), vertical base AO gradient along wall skirts, dark eave shadow beneath roofs, and recessed archway interiors.
- **Natural Persian Historical Palette**:
  - **Adobe / Kahgel Mud-Brick**: Warm ochre-cream `#E0C9A0`, sun-baked clay `#C5A778`, deep umber mortar `#8A6C44`, straw flecks `#F0D998`.
  - **Earthen Thatch / Straw-Clay Roofs**: Golden dry straw `#CFA95C`, weathered reed `#A68240`, packed mud ridge `#8A6C3B`.
  - **Ashlar Limestone Masonry**: Sunlit `#E3D2AF`, mid `#BFA982`, shadow `#8C7756`.
  - **Terracotta Baked Tile**: `#A64129` (friendly), `#6B242B` (rival), glazed turquoise accent `#2E8E8B` for wealthy/upgraded structures.
  - **Forged Metals**: Dark iron `#4A5059`, brushed steel `#9EA8B5`, Persian bronze `#B88A44`, gold trim `#F2C94C`.
  - **Olive, Cypress & Meadow Greens**: Sunlit olive `#6EA84A`, deep cypress `#214F22`, autumn amber `#C77328`.
  - **Heraldry**: Player crimson `#C23026` + gold `#F7D45E`; Enemy plum `#332138` + crimson `#CC2F3F`; Neutral saffron `#D9A629`.

---

## 3. Procedural Material & Texture Library (`SurfaceTextures.kt`)

All surfaces combine directional lighting gradients with seamless periodic micro-textures composited with multiply/alpha blending:

1. **Stone Masonry** (`stoneShader`) — ashlar blocks, mortar lines, carved corner quoins.
2. **Dark Oak Timber** (`woodShader`) — wood grain, vertical planks, cross-beams.
3. **Meadow Grass & Soil** (`grassShader`, `soilShader`) — blades, organic clumps, pebbles.
4. **Terracotta Roof Tiles** (`roofShader`) — curved overlapping clay shingles.
5. **Desert Sand & Granite** (`sandShader`, `graniteShader`) — wind ripples, strata cracks.
6. **Water Caustics** (`waterShader`) — ridged refractive shimmer web.
7. **Persian Mud-Brick / Kahgel Adobe** (`mudBrickShader`) — hand-plastered straw-flecked clay courses with fine shrinkage cracks and pitted plaster wear.
8. **Straw-and-Clay Thatch Roofing** (`thatchRoofShader`) — layered dry reed bundles, packed earthen clay binding, irregular sunlit highlights.
9. **Forged Metal** (`metalShader`) — brushed iron/bronze/steel sheen with subtle hammered pits & rivet grain.
10. **Woven Fabric & Textile** (`fabricShader`) — subtle linen/silk crosshatch for tunics, sashes, rugs, and banners.
11. **Stitched Leather** (`leatherShader`) — warm tanned grain for boots, bracers, belts, saddles, and harnesses.

---

## 4. Architecture & Upgrade Progression (`PixelArtAtlas.kt`)

- Every building accepts `(type, faction, level = 1, variant = 0)`:
  - **Residential (`HOUSE`) — 4 distinct Persian variants**:
    - `variant 0`: Rural **mud-brick & kahgel straw-clay cottage** with protruding wooden roof rafters, curved wooden doorway, clay amphora, and packed earth plinth.
    - `variant 1`: **Timber-beamed plastered farmhouse** with small leaning thatch porch, lattice window, hay bale, and hearth chimney.
    - `variant 2`: **Traditional courtyard adobe dwelling** with stepped stone base, flat parapet roof, wooden rafters, woven hanging rug/cloth, and rooftop storage jars.
    - `variant 3`: **Wealthier merchant townhome** with two-tier facade, arched lattice windows, terracotta cornice trim, and turquoise glazed accent tiles.
  - **Visual Upgrade Levels (1 → 2 → 3)**:
    - **Level 1**: Authentic baseline materials (mud-brick/timber/thatch), basic utility props.
    - **Level 2**: Dressed **stone foundation plinth**, reinforced timber/brick cornice trim, extra functional props (sacks, crates, barrels, lantern/torch), refined eaves.
    - **Level 3**: **Architectural refinement** — upper parapet/balcony/turret accents, glazed turquoise/terracotta decorative frieze, heraldic pennant finial, glowing evening courtyard lanterns, and richer masonry detailing.
- **Seamless Walls, Towers & Gates (`WallAutoTiler.kt`)**:
  - Preserves full 4-bit cardinal bitmask auto-tiling (16 shapes), continuous masonry/palisade junctions, battlement merlons, tower/gate connections, and smoothly animated gatehouse doors & rising iron portcullis.

---

## 5. Character Diversity & Costumes (`UnitSpriteRenderer.kt`)

- Deterministic per-unit `variant = unit.id and 3` (4 unique individuals per unit class):
  - **Skin tones**: Light olive, warm wheat, sun-bronzed, deep umber.
  - **Expressive faces**: Distinct eye tint/placement, eyebrows, nose bridge shading, mouth hint, varied hairstyles (short, wavy, braided, curly), and facial hair (clean-shaven, trimmed beard, full sage beard, curved Persian mustache).
  - **Body proportions**: Subtle shoulder width and height diversity across variants and roles.
  - **Historical Persian costumes**: Lamellar/scale chest armor, quilted aketon tunics, conical bronze/steel helms with cheek guards & nasal bars, wrapped turbans & headscarves, embroidered waist sashes, stitched leather bracers/boots, work aprons, and heraldic cloaks.

---

## 6. Realistic Wildlife & Anatomy (`UnitSpriteRenderer.kt`)

- Deterministic per-animal `variant = animal.id % 3`:
  - **Deer**: Antlered tawny stag, lighter dappled doe, dark highland stag.
  - **Sheep**: Classic cream wool, brown-faced spotted ewe, curled-horn dark-fleece ram.
  - **Wolf**: Timber grey, charcoal alpha, tawny steppe wolf.
  - **Bird**: White dove, brown falcon/hawk, slate raven.
  - **Fish**: Silver-blue river carp, golden-orange koi/trout, emerald-slate trout.

---

## 7. Dynamic Biome Weather & Performance LOD

- **`EnvironmentWeatherRenderer.kt`** provides subtle, readable biome-aware weather driven smoothly by `mapTemplate`, `dayNumber`, and `timeOfDay`:
  - `CLEAR` (sunlit golden atmosphere)
  - `LIGHT_RAIN` (cool mist haze, angled rain streaks, wet ground sheen, expanding puddle ripples)
  - `MIST` (soft drifting valley fog bands along horizon edges)
  - `DESERT_DUST` (warm amber drifting dust veils across desert biomes)
  - `HIGHLAND_SNOW` (gentle crisp parallax snowflakes in mountain/highland maps)
- **LOD Strategy**:
  - Distance & zoom-aware animation throttling for distant wildlife/water sparkles.
  - Nearest-neighbor crisp scaling when zoomed in (`>= 0.85f`), low-filter anti-shimmering when zoomed out (`< 0.85f`).
  - Automated sprite completeness and dimension verification via `AssetValidator.kt`.
