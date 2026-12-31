# Image credits and licensing

Every storefront image lives in `src/main/resources/static/images/` and is served by the backend. All 36 files are real photographs from [Unsplash](https://unsplash.com), used under the [Unsplash License](https://unsplash.com/license).

## License

The Unsplash License allows free use, including commercial use, and allows modifying the photos. It requires no permission and no attribution, but we credit every photographer below anyway. It does not allow:

- selling a photo unaltered, as a print or as a stock image;
- compiling the photos into a competing image service.

On 2026-12-31 the source page of each photo was checked, and each said "Free to use under the Unsplash License". None of them is an Unsplash+ (paid) photo.

Each photo was downloaded once through Unsplash's download endpoint, which records the download for the photographer as Unsplash's guidelines ask. The file was then taken from `images.unsplash.com`, cropped to the aspect ratio of its slot and converted to WebP with `cwebp` (quality 70 to 80, metadata stripped). The site never hotlinks Unsplash.

## Model releases and brands

Some photos show recognizable people. Unsplash photos come with no model or property release. They work for showing catalogue items. Don't use them in campaigns or ads that suggest a person endorses the store.

Photos with visible third-party branding were rejected. Where an otherwise suitable photo had a small brand mark, the mark was removed by retouching. Those files are flagged in the **Edits** column below.

Some photographers are brand accounts: mahabis footwear, ZEELOOL Glasses, Rainier Watch, Nordgreen and Brando Makes Branding. Their photos are under the same Unsplash License. No logo of theirs is visible in the files we use.

## Files

Sizes: products are 1200×1600 (3:4), categories are 1600×1200 (4:3, centred subject because the frontend crops them to 4:5, 16:9 and 4:3), and promotions are 2000×1125 (16:9).

### Promotions (`images/promotions/`)

| File | Used for | Photographer | Source | Edits |
|---|---|---|---|---|
| `new-season.webp` | Home hero "New season arrivals" | Ansis Kančs | https://unsplash.com/photos/WmkzeoiPhoE | crop |
| `accessories-edit.webp` | Promotion "Accessories edit" | S O C I A L . C U T | https://unsplash.com/photos/aXJdmnxauwY | crop |

### Categories (`images/categories/`)

| File | Used for | Photographer | Source | Edits |
|---|---|---|---|---|
| `men.webp` | Men | Nordgreen | https://unsplash.com/photos/kO4Zg74TMI4 | crop |
| `women.webp` | Women | Allan Lainez | https://unsplash.com/photos/I7o_7DMsfSI | crop |
| `kids.webp` | Kids | Atiyeh Fathi | https://unsplash.com/photos/GwxssjtH4yE | crop |
| `shoes.webp` | Shoes | Husien Bisky | https://unsplash.com/photos/ju-B5nlGXzE | crop |
| `accessories.webp` | Accessories | Irene Kredenets | https://unsplash.com/photos/tcVH_BwHtrc | crop |

### Products (`images/products/`)

| File | Used for | Photographer | Source | Edits |
|---|---|---|---|---|
| `men-classic-oxford-shirt-light-blue.webp` | Classic Oxford Shirt, light blue | Beatriz Cattel | https://unsplash.com/photos/az3QxXQ7Fqc | crop; **embroidered chest logo removed** |
| `men-classic-oxford-shirt-white.webp` | Classic Oxford Shirt, white | Mahdi Bafande | https://unsplash.com/photos/npyWFYpHQ94 | crop; **embroidered chest logo removed** |
| `men-slim-chino-trousers-beige.webp` | Slim Chino Trousers, beige | Victor Melo | https://unsplash.com/photos/11EcYFbVGv0 | crop |
| `men-slim-chino-trousers-navy.webp` | Slim Chino Trousers, navy | ALIREZA Pandkhahi | https://unsplash.com/photos/u5JaTm7Bdm8 | crop |
| `men-wool-blend-overcoat.webp` | Wool Blend Overcoat | Ante Samarzija | https://unsplash.com/photos/4nsADl_RhW4 | crop |
| `men-essential-crew-tee.webp` | Essential Crew Neck T-Shirt | Sahil Moosa | https://unsplash.com/photos/s27B05TjXxw | crop |
| `men-lightweight-performance-hooded-windbreaker-jacket-with-packable-pocket.webp` | Hooded Windbreaker Jacket | mansoor jokar | https://unsplash.com/photos/a7DWSo1ItxU | crop |
| `men-retired-denim-vest.webp` | Denim Vest (discontinued) | Emmanuel Black | https://unsplash.com/photos/vJTqeiskLKY | crop |
| `women-floral-midi-dress.webp` | Floral Midi Dress | IMANA | https://unsplash.com/photos/2BZs-NKM4ww | crop |
| `women-cable-knit-sweater-cream.webp` | Cable Knit Sweater, cream | Ihor Rapita | https://unsplash.com/photos/m2chM9O-ZHs | crop |
| `women-cable-knit-sweater-grey.webp` | Cable Knit Sweater, grey | Grzegorz Rakowski | https://unsplash.com/photos/WBUERPu2roQ | crop |
| `women-high-rise-straight-jeans.webp` | High-Rise Straight Jeans | ola szkolda | https://unsplash.com/photos/m_G2liH5LQw | crop |
| `women-silk-blend-blouse.webp` | Silk Blend Blouse | Vishwanath Negi | https://unsplash.com/photos/S93BN-GJV4Y | crop |
| `women-belted-trench-coat.webp` | Belted Trench Coat | Vadim Berg | https://unsplash.com/photos/C1MRmjaASc4 | crop |
| `women-ribbed-tank-top-white.webp` | Ribbed Tank Top, white | engin akyurt | https://unsplash.com/photos/gfWzO-eCYkk | crop |
| `women-ribbed-tank-top-black.webp` | Ribbed Tank Top, black | Nicole Geri | https://unsplash.com/photos/M3kuBxfzExs | crop |
| `shoes-white-leather-sneakers.webp` | White Leather Sneakers | Jordan Hou | https://unsplash.com/photos/oX5pCZd7ua8 | crop |
| `shoes-chelsea-boots.webp` | Suede Chelsea Boots | Noah Smith | https://unsplash.com/photos/miNo_SFAcws | crop |
| `shoes-running-trainers-grey.webp` | Cushioned Running Trainers, grey | Rohit Sharma | https://unsplash.com/photos/VeW_kL0isfs | crop |
| `shoes-running-trainers-black.webp` | Cushioned Running Trainers, black | Nikolai Chernichenko | https://unsplash.com/photos/wodKMXpXsMA | crop; **stripe logo on the tongue removed** |
| `shoes-leather-sandals.webp` | Leather Strap Sandals | Wander Fleur | https://unsplash.com/photos/b_k6k7McqcE | crop |
| `shoes-canvas-slip-ons.webp` | Canvas Slip-Ons | mahabis footwear | https://unsplash.com/photos/dv5AJQJ6ay8 | crop; **embossed brand name on the sole removed** |
| `acc-leather-belt.webp` | Leather Belt | saeed karimi | https://unsplash.com/photos/rH16wMV8ImM | crop |
| `acc-wool-beanie-grey.webp` | Wool Beanie, grey | Rainier Watch | https://unsplash.com/photos/2MMaMLOECjA | crop; **woven logo label removed** |
| `acc-wool-beanie-navy.webp` | Wool Beanie, navy | Rainier Watch | https://unsplash.com/photos/AHKaxRjLvKk | crop; **woven logo label removed** |
| `acc-canvas-tote-bag.webp` | Canvas Tote Bag | Brando Makes Branding | https://unsplash.com/photos/smTDI-z1rlY | crop; **printed logo removed** |
| `acc-silk-scarf.webp` | Printed Silk Scarf | Peter Mode | https://unsplash.com/photos/uI8UxlC3pPM | crop |
| `acc-classic-sunglasses-black.webp` | Classic Sunglasses, black | Laura Chouette | https://unsplash.com/photos/gTyISPDRKfg | crop |
| `acc-classic-sunglasses-tortoiseshell.webp` | Classic Sunglasses, tortoiseshell | ZEELOOL Glasses | https://unsplash.com/photos/jS-vBufwKyY | crop |

## Known approximations

The photos are stand-ins for the store's own product photography. A few of them match their product only approximately:

- **Slim Chino Trousers, navy**: the photo shows navy tailored trousers worn with a matching jacket, not chinos alone.
- **Hooded Windbreaker Jacket**: the photo shows a dark green hooded jacket. The product color is olive.
- **Cable Knit Sweater, cream**: the photo shows a rib knit, not a cable knit.
- **Leather Belt**: the photo shows a woven leather belt.

The alt texts in `docker/mongo-init/seed.js` describe what each photo actually shows.
