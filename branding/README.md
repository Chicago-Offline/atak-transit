# atak-transit branding

## The mark

A transit roundel — bar-and-circle, the system-identity form used by transit
networks worldwide. Chosen over a vehicle pictogram deliberately: a bus or rail
silhouette names *one mode*, and this plugin is mode-agnostic and multi-agency.

Two pieces, one family:

| asset | use |
|---|---|
| `logo-wordmark.svg` | logo — README, docs, web. Roundel with `TRANSIT` knocked out of the bar |
| `icon-roundel.svg` | app and toolbar icons — bare roundel, no text |

The split exists because the wordmark is illegible below ~96px. Anywhere the
mark renders small, use the bare roundel.

## Specs

Matches the ATAK plugin-drawer house style:

- 256×256 PNG, rounded-square tile, corner radius 45px at 256
- tile `#121212`, glyph `#F8F8F8`
- monochrome — saturation is exactly 0, verify before shipping
- no gradients, no glow, no color

Wordmark is **Gill Sans Bold**, 70px / 3px letter-spacing. Johnston is the
authentic Underground face; Gill Sans descends from it directly (Eric Gill was
Johnston's student) and ships as a system font, so the SVG renders without
embedding.

## Regenerating

```sh
# tile
magick -size 256x256 xc:none -fill '#121212' \
  -draw 'roundrectangle 0,0 255,255 45,45' tile.png

# icon
rsvg-convert -w 208 -h 208 icon-roundel.svg -o glyph.png
magick tile.png glyph.png -gravity center -composite icon-mono-256.png

# ATAK's toolbar tints the whole nontransparent area; do not include the tile.
magick glyph.png -background none -gravity center -extent 256x256 ic_toolbar.png

# verify monochrome — must print 0
magick icon-mono-256.png -alpha remove -colorspace HSL \
  -channel G -separate +channel -format '%[fx:mean]\n' info:

# wordmark
rsvg-convert -w 1600 -h 900 logo-wordmark.svg -o logo-wordmark-1600.png
```

Installed copies live at `plugin/app/src/main/res/drawable/ic_launcher.png`
and `plugin/docs/user_manual/plugin_icon.png`. The transparent toolbar glyph is
`plugin/app/src/main/res/drawable/ic_toolbar.png`. All are generated — edit
the SVG and re-render, don't touch the PNGs.

## Before public release

Transport for London enforces the roundel as a registered mark. A bare
bar-and-circle is used by many agencies and is low risk; roundel-plus-wordmark
is the most TfL-specific form of it. Worth a review before any marketplace
listing. `cand-roundel-square.svg` is a pre-drawn hedge — same construction,
rounded square instead of a circle.
