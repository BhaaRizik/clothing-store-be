db = db.getSiblingDB('clothing_store');

const text = (en, he, ar) => ({ en: en, he: he, ar: ar });

if (db.promotions.countDocuments({}) === 0) {
  const promotionCreatedAt = new Date();
  const promotion = (p) => ({
    _id: ObjectId(),
    title: p.title,
    subtitle: p.subtitle,
    imageUrl: p.imageUrl,
    imageAlt: p.imageAlt,
    ctaLabel: p.ctaLabel,
    ctaUrl: p.ctaUrl,
    displayOrder: NumberInt(p.displayOrder),
    active: p.active,
    startsAt: null,
    endsAt: null,
    createdAt: promotionCreatedAt,
    updatedAt: promotionCreatedAt,
  });

  db.promotions.insertMany([
    promotion({
      title: text('New season arrivals', 'חדשים לעונה', 'وصل حديثاً لهذا الموسم'),
      subtitle: text('Discover the new collection of coats, knitwear and dresses.',
        'גלו את הקולקציה החדשה של מעילים, סריגים ושמלות.',
        'اكتشفوا التشكيلة الجديدة من المعاطف والملابس المحبوكة والفساتين.'),
      imageUrl: '/images/promotions/new-season.svg',
      imageAlt: text('Layered coats and knitwear from the new season collection in warm autumn tones',
        'מעילים וסריגים בשכבות מקולקציית העונה החדשה בגוונים סתוויים חמים',
        'معاطف وملابس محبوكة بإطلالة متعددة الطبقات من تشكيلة الموسم الجديد بألوان خريفية دافئة'),
      ctaLabel: text('Shop women', 'לקולקציית הנשים', 'تسوّقوا قسم النساء'),
      ctaUrl: '/categories/women',
      displayOrder: 1,
      active: true,
    }),
    promotion({
      title: text('Accessories edit', 'מבחר אקססוריז', 'مختارات الإكسسوارات'),
      subtitle: text('Finishing touches for every outfit.', 'הנגיעות האחרונות לכל לוק.',
        'لمسات أخيرة تكمّل كل إطلالة.'),
      imageUrl: '/images/promotions/accessories-edit.svg',
      imageAlt: text('Sunglasses, a silk scarf and a leather belt arranged on a soft blue background',
        'משקפי שמש, צעיף משי וחגורת עור מסודרים על רקע כחול רך',
        'نظارة شمسية ووشاح حريري وحزام جلدي مرتّبة على خلفية زرقاء هادئة'),
      ctaLabel: text('Shop accessories', 'לקולקציית האקססוריז', 'تسوّقوا الإكسسوارات'),
      ctaUrl: '/categories/accessories',
      displayOrder: 2,
      active: true,
    }),
    promotion({
      title: text('Archived campaign', 'קמפיין מהארכיון', 'حملة مؤرشفة'),
      subtitle: text('A past campaign that is hidden from the storefront.', 'קמפיין קודם שמוסתר מהחנות.',
        'حملة سابقة مخفية عن واجهة المتجر.'),
      imageUrl: '/images/promotions/new-season.svg',
      imageAlt: text('Layered coats and knitwear in warm autumn tones',
        'מעילים וסריגים בשכבות בגוונים סתוויים חמים',
        'معاطف وملابس محبوكة بإطلالة متعددة الطبقات بألوان خريفية دافئة'),
      ctaLabel: null,
      ctaUrl: null,
      displayOrder: 3,
      active: false,
    }),
  ]);
  db.promotions.createIndex({ active: 1, displayOrder: 1 }, { name: 'ix_promotions_active_order' });
  print(`[seed] promotions seeded: ${db.promotions.countDocuments({})} promotions ` +
    `(${db.promotions.countDocuments({ active: true })} active).`);
}

const colorNames = {
  'light-blue': text('Light blue', 'תכלת', 'أزرق فاتح'),
  'white': text('White', 'לבן', 'أبيض'),
  'beige': text('Beige', "בז'", 'بيج'),
  'navy': text('Navy', 'כחול נייבי', 'كحلي'),
  'charcoal': text('Charcoal', 'אפור פחם', 'فحمي'),
  'black': text('Black', 'שחור', 'أسود'),
  'olive': text('Olive', 'ירוק זית', 'زيتي'),
  'washed-blue': text('Washed blue', 'כחול דהוי', 'أزرق باهت'),
  'floral-print': text('Floral print', 'הדפס פרחוני', 'نقشة زهور'),
  'cream': text('Cream', 'שמנת', 'كريمي'),
  'grey': text('Grey', 'אפור', 'رمادي'),
  'mid-blue': text('Mid blue', 'כחול בינוני', 'أزرق متوسط'),
  'ivory': text('Ivory', 'שנהב', 'عاجي'),
  'camel': text('Camel', 'קאמל', 'جملي'),
  'brown-suede': text('Brown suede', 'זמש חום', 'شمواه بني'),
  'tan': text('Tan', 'חום בהיר', 'بني فاتح'),
  'tortoiseshell': text('Tortoiseshell', 'דוגמת צב', 'صدف السلحفاة'),
};

const colorImage = (slug, colorCode, alt) => ({
  url: `/images/catalog/${slug}-${colorCode}.svg`,
  alt: alt,
  color: colorCode,
});

const colorTaggedImages = {
  'men-classic-oxford-shirt': [
    colorImage('men-classic-oxford-shirt', 'light-blue', text('Light blue Oxford shirt on a hanger',
      'חולצת אוקספורד בתכלת על קולב', 'قميص أكسفورد أزرق فاتح على علّاقة')),
    colorImage('men-classic-oxford-shirt', 'white', text('White Oxford shirt on a hanger',
      'חולצת אוקספורד לבנה על קולב', 'قميص أكسفورد أبيض على علّاقة')),
  ],
  'men-slim-chino-trousers': [
    colorImage('men-slim-chino-trousers', 'beige', text('Beige slim chino trousers',
      "מכנסי צ'ינו בגזרה צרה בצבע בז'", 'بنطال تشينو بقصة ضيقة باللون البيج')),
    colorImage('men-slim-chino-trousers', 'navy', text('Navy slim chino trousers',
      "מכנסי צ'ינו בגזרה צרה בכחול נייבי", 'بنطال تشينو بقصة ضيقة باللون الكحلي')),
  ],
  'women-cable-knit-sweater': [
    colorImage('women-cable-knit-sweater', 'cream', text('Cream cable knit sweater',
      'סוודר בסריגת צמות בצבע שמנת', 'كنزة محبوكة بنقشة الضفائر باللون الكريمي')),
    colorImage('women-cable-knit-sweater', 'grey', text('Grey cable knit sweater',
      'סוודר בסריגת צמות באפור', 'كنزة محبوكة بنقشة الضفائر باللون الرمادي')),
  ],
  'women-ribbed-tank-top': [
    colorImage('women-ribbed-tank-top', 'white', text('White ribbed tank top',
      'גופיית ריב לבנה', 'توب مضلّع بدون أكمام باللون الأبيض')),
    colorImage('women-ribbed-tank-top', 'black', text('Black ribbed tank top',
      'גופיית ריב שחורה', 'توب مضلّع بدون أكمام باللون الأسود')),
  ],
  'shoes-running-trainers': [
    colorImage('shoes-running-trainers', 'grey', text('Grey running trainers',
      'נעלי ריצה אפורות', 'حذاء جري رمادي')),
    colorImage('shoes-running-trainers', 'black', text('Black running trainers',
      'נעלי ריצה שחורות', 'حذاء جري أسود')),
  ],
  'acc-wool-beanie': [
    colorImage('acc-wool-beanie', 'grey', text('Grey ribbed wool beanie',
      'כובע גרב מצמר בסריגת ריב באפור', 'قبعة صوفية مضلّعة باللون الرمادي')),
    colorImage('acc-wool-beanie', 'navy', text('Navy ribbed wool beanie',
      'כובע גרב מצמר בסריגת ריב בכחול נייבי', 'قبعة صوفية مضلّعة باللون الكحلي')),
  ],
  'acc-classic-sunglasses': [
    colorImage('acc-classic-sunglasses', 'black', text('Black acetate sunglasses',
      'משקפי שמש מאצטט שחור', 'نظارة شمسية من الأسيتات الأسود')),
    colorImage('acc-classic-sunglasses', 'tortoiseshell', text('Tortoiseshell acetate sunglasses',
      'משקפי שמש מאצטט בדוגמת צב', 'نظارة شمسية من الأسيتات بنقشة صدف السلحفاة')),
  ],
};

if (db.categories.countDocuments({}) > 0) {
  print('[seed] categories already present - skipping catalog seed (database is not empty).');
} else {
  const now = new Date();
  const daysAgo = (d) => new Date(now.getTime() - d * 24 * 60 * 60 * 1000);
  const money = (v) => NumberDecimal(v);
  const img = (slug, alt) => [{ url: `/images/catalog/${slug}.svg`, alt: alt }];

  const cat = {
    men: ObjectId(),
    women: ObjectId(),
    kids: ObjectId(),
    shoes: ObjectId(),
    accessories: ObjectId(),
    archive: ObjectId(),
  };

  const category = (id, slug, name, description, displayOrder, active, imageUrl) => ({
    _id: id,
    slug: slug,
    name: name,
    description: description,
    parentId: null,
    imageUrl: imageUrl,
    displayOrder: NumberInt(displayOrder),
    active: active,
    createdAt: daysAgo(120),
    updatedAt: daysAgo(120),
  });

  db.categories.insertMany([
    category(cat.men, 'men', text('Men', 'גברים', 'رجال'),
      text('Shirts, trousers, jackets and everyday essentials for men.',
        "חולצות, מכנסיים, ז'קטים ופריטי יסוד יומיומיים לגברים.",
        'قمصان وسراويل وسترات وأساسيات يومية للرجال.'),
      1, true, '/images/catalog/category-men.svg'),
    category(cat.women, 'women', text('Women', 'נשים', 'نساء'),
      text('Dresses, tops, knitwear and outerwear for women.', 'שמלות, טופים, סריגים והלבשה עליונה לנשים.',
        'فساتين وبلوزات وملابس محبوكة وملابس خارجية للنساء.'),
      2, true, '/images/catalog/category-women.svg'),
    category(cat.kids, 'kids', text('Kids', 'ילדים', 'أطفال'),
      text('Comfortable clothing for children.', 'בגדים נוחים לילדים.', 'ملابس مريحة للأطفال.'),
      3, true, null),
    category(cat.shoes, 'shoes', text('Shoes', 'נעליים', 'أحذية'),
      text('Sneakers, boots and sandals.', 'סניקרס, מגפיים וסנדלים.', 'أحذية رياضية وأحذية طويلة وصنادل.'),
      4, true, '/images/catalog/category-shoes.svg'),
    category(cat.accessories, 'accessories', text('Accessories', 'אקססוריז', 'إكسسوارات'), null,
      5, true, '/images/catalog/category-accessories.svg'),
    category(cat.archive, 'archive', text('Archive', 'ארכיון', 'الأرشيف'),
      text('Retired collection - hidden from the storefront.', 'קולקציה שירדה מהמכירה – מוסתרת מהחנות.',
        'تشكيلة متوقفة - مخفية عن واجهة المتجر.'),
      6, false, null),
  ]);

  const product = (p) => ({
    _id: ObjectId(),
    slug: p.slug,
    name: p.name,
    description: p.description,
    categoryId: p.categoryId,
    brand: p.brand === undefined ? null : p.brand,
    images: colorTaggedImages[p.slug] || p.images,
    basePrice: money(p.basePrice),
    salePrice: p.salePrice ? money(p.salePrice) : null,
    active: p.active === undefined ? true : p.active,
    featured: p.featured === true,
    createdAt: daysAgo(p.ageDays),
    updatedAt: daysAgo(Math.max(0, p.ageDays - 1)),
  });

  const products = [
    { slug: 'men-classic-oxford-shirt', categoryId: cat.men, brand: 'Northline',
      name: text('Classic Oxford Shirt',
        'חולצת אוקספורד קלאסית',
        'قميص أكسفورد كلاسيكي'),
      description: text('Breathable cotton Oxford shirt with a button-down collar.',
        'חולצת אוקספורד מכותנה נושמת עם צווארון מכופתר.',
        'قميص أكسفورد من قطن يسمح بمرور الهواء، بياقة مثبّتة بأزرار.'),
      basePrice: '49.90', featured: true, ageDays: 2,
      images: img('men-classic-oxford-shirt', text('Light blue Oxford shirt on a hanger',
        'חולצת אוקספורד בתכלת על קולב',
        'قميص أكسفورد أزرق فاتح على علّاقة')) },
    { slug: 'men-slim-chino-trousers', categoryId: cat.men, brand: 'Northline',
      name: text('Slim Chino Trousers',
        "מכנסי צ'ינו בגזרה צרה",
        'بنطال تشينو بقصة ضيقة'),
      description: text('Slim-fit stretch chinos for everyday wear.',
        "מכנסי צ'ינו נמתחים בגזרה צרה ללבוש יומיומי.",
        'بنطال تشينو مرن بقصة ضيقة للارتداء اليومي.'),
      basePrice: '59.90', salePrice: '44.90', ageDays: 9,
      images: img('men-slim-chino-trousers', text('Beige slim chino trousers',
        "מכנסי צ'ינו בגזרה צרה בצבע בז'",
        'بنطال تشينو بقصة ضيقة باللون البيج')) },
    { slug: 'men-wool-blend-overcoat', categoryId: cat.men, brand: 'Atelier Grey',
      name: text('Wool Blend Overcoat',
        'מעיל ארוך מתערובת צמר',
        'معطف طويل من مزيج الصوف'),
      description: text('Tailored single-breasted overcoat in a warm wool blend.',
        'מעיל ארוך מחויט בסגירה בודדת, מתערובת צמר חמה.',
        'معطف طويل مفصّل بصف أزرار واحد من مزيج صوفي دافئ.'),
      basePrice: '189.00', ageDays: 21,
      images: img('men-wool-blend-overcoat', text('Charcoal wool overcoat',
        'מעיל צמר ארוך באפור פחם',
        'معطف صوفي طويل باللون الفحمي')) },
    { slug: 'men-essential-crew-tee', categoryId: cat.men, brand: null,
      name: text('Essential Crew Neck T-Shirt',
        'טי-שירט בסיסית עם צווארון עגול',
        'تيشيرت أساسي بياقة دائرية'),
      description: text('Soft organic cotton crew neck tee.',
        'טי-שירט רכה מכותנה אורגנית עם צווארון עגול.',
        'تيشيرت ناعم من القطن العضوي بياقة دائرية.'),
      basePrice: '19.90', ageDays: 35,
      images: [] },
    { slug: 'men-lightweight-performance-hooded-windbreaker-jacket-with-packable-pocket', categoryId: cat.men, brand: 'Trailform',
      name: text('Lightweight Water-Repellent Performance Hooded Windbreaker Jacket with Packable Pocket and Reflective Details',
        "ז'קט רוח קל ודוחה מים עם קפוצ'ון, כיס אחסון מתקפל ופרטים מחזירי אור",
        'سترة واقية من الرياح خفيفة الوزن وطاردة للماء بقبعة وجيب قابل للطي وتفاصيل عاكسة'),
      description: text('Packable windbreaker for running and travel; folds into its own chest pocket.',
        "ז'קט רוח מתקפל לריצה ולטיולים; מתקפל לתוך כיס החזה שלו.",
        'سترة واقية من الرياح قابلة للطي للجري والسفر، تُطوى داخل جيب الصدر الخاص بها.'),
      basePrice: '79.90', salePrice: '59.90', ageDays: 14,
      images: img('men-lightweight-performance-hooded-windbreaker-jacket-with-packable-pocket', text('Olive hooded windbreaker jacket',
        "ז'קט רוח עם קפוצ'ון בירוק זית",
        'سترة واقية من الرياح بقبعة باللون الزيتي')) },
    { slug: 'men-retired-denim-vest', categoryId: cat.men, brand: 'Northline',
      name: text('Denim Vest (Discontinued)',
        "וסט ג'ינס (הופסק)",
        'صدرية جينز (متوقفة)'),
      description: text('Discontinued item kept for testing inactive products.',
        'פריט שהופסק ונשמר לבדיקת מוצרים לא פעילים.',
        'منتج متوقف محفوظ لاختبار المنتجات غير النشطة.'),
      basePrice: '39.90', active: false, ageDays: 1,
      images: img('men-retired-denim-vest', text('Washed denim vest',
        "וסט ג'ינס דהוי",
        'صدرية جينز باهتة')) },

    { slug: 'women-floral-midi-dress', categoryId: cat.women, brand: 'Maison Lila',
      name: text('Floral Midi Dress',
        'שמלת מידי פרחונית',
        'فستان ميدي بنقشة الزهور'),
      description: text('Flowing midi dress with a floral print and tie waist.',
        'שמלת מידי זורמת בהדפס פרחוני עם קשירה במותן.',
        'فستان ميدي منسدل بنقشة زهور وحزام معقود عند الخصر.'),
      basePrice: '69.90', featured: true, ageDays: 3,
      images: img('women-floral-midi-dress', text('Floral print midi dress',
        'שמלת מידי בהדפס פרחוני',
        'فستان ميدي بنقشة الزهور')) },
    { slug: 'women-cable-knit-sweater', categoryId: cat.women, brand: 'Maison Lila',
      name: text('Cable Knit Sweater',
        'סוודר בסריגת צמות',
        'كنزة محبوكة بنقشة الضفائر'),
      description: text('Chunky cable knit sweater in soft merino blend.',
        'סוודר עבה בסריגת צמות מתערובת מרינו רכה.',
        'كنزة سميكة محبوكة بنقشة الضفائر من مزيج صوف الميرينو الناعم.'),
      basePrice: '79.00', salePrice: '59.00', ageDays: 11,
      images: img('women-cable-knit-sweater', text('Cream cable knit sweater',
        'סוודר בסריגת צמות בצבע שמנת',
        'كنزة محبوكة بنقشة الضفائر باللون الكريمي')) },
    { slug: 'women-high-rise-straight-jeans', categoryId: cat.women, brand: 'Indigo & Co',
      name: text('High-Rise Straight Jeans',
        "ג'ינס ישר בגזרה גבוהה",
        'جينز مستقيم بخصر عالٍ'),
      description: text('High-rise straight-leg jeans in rigid denim.',
        "ג'ינס בגזרה גבוהה עם רגל ישרה מדנים קשיח.",
        'جينز بخصر عالٍ وساق مستقيمة من الدنيم المتين غير المطاطي.'),
      basePrice: '64.90', ageDays: 18,
      images: img('women-high-rise-straight-jeans', text('Mid-blue straight leg jeans',
        "ג'ינס ברגל ישרה בכחול בינוני",
        'جينز بساق مستقيمة باللون الأزرق المتوسط')) },
    { slug: 'women-silk-blend-blouse', categoryId: cat.women, brand: null,
      name: text('Silk Blend Blouse',
        'חולצה מתערובת משי',
        'بلوزة من مزيج الحرير'),
      description: text('Relaxed blouse with a subtle sheen.',
        'חולצה בגזרה רפויה עם ברק עדין.',
        'بلوزة بقصة واسعة ولمعة خفيفة.'),
      basePrice: '54.90', ageDays: 27,
      images: [] },
    { slug: 'women-belted-trench-coat', categoryId: cat.women, brand: 'Atelier Grey',
      name: text('Belted Trench Coat',
        "מעיל טרנץ' עם חגורה",
        'معطف ترنش بحزام'),
      description: text('Classic double-breasted trench coat with belt.',
        "מעיל טרנץ' קלאסי בסגירה כפולה עם חגורה.",
        'معطف ترنش كلاسيكي بصفّين من الأزرار مع حزام.'),
      basePrice: '159.00', featured: true, ageDays: 6,
      images: img('women-belted-trench-coat', text('Camel trench coat with belt',
        "מעיל טרנץ' בצבע קאמל עם חגורה",
        'معطف ترنش جملي اللون مع حزام')) },
    { slug: 'women-ribbed-tank-top', categoryId: cat.women, brand: 'Indigo & Co',
      name: text('Ribbed Tank Top',
        'גופיית ריב',
        'توب مضلّع بدون أكمام'),
      description: text('Fitted ribbed tank top, a layering essential.',
        'גופיית ריב צמודה, פריט בסיס ללבוש בשכבות.',
        'توب مضلّع ضيق بدون أكمام، قطعة أساسية لإطلالات الطبقات.'),
      basePrice: '14.90', ageDays: 40,
      images: img('women-ribbed-tank-top', text('White ribbed tank top',
        'גופיית ריב לבנה',
        'توب مضلّع بدون أكمام باللون الأبيض')) },

    { slug: 'shoes-white-leather-sneakers', categoryId: cat.shoes, brand: 'Stride',
      name: text('White Leather Sneakers',
        'סניקרס עור לבנות',
        'حذاء رياضي جلدي أبيض'),
      description: text('Minimal low-top sneakers in smooth leather.',
        'סניקרס נמוכות בעיצוב מינימליסטי מעור חלק.',
        'حذاء رياضي منخفض بتصميم بسيط من الجلد الناعم.'),
      basePrice: '89.90', featured: true, ageDays: 4,
      images: img('shoes-white-leather-sneakers', text('Pair of white leather sneakers',
        'זוג סניקרס עור לבנות',
        'زوج من الأحذية الرياضية الجلدية البيضاء')) },
    { slug: 'shoes-chelsea-boots', categoryId: cat.shoes, brand: 'Stride',
      name: text('Suede Chelsea Boots',
        "מגפי צ'לסי מזמש",
        'حذاء تشيلسي من الشمواه'),
      description: text('Suede Chelsea boots with elastic side panels.',
        "מגפי צ'לסי מזמש עם פאנלים גמישים בצדדים.",
        'حذاء تشيلسي من الشمواه بجوانب مطاطية.'),
      basePrice: '129.00', salePrice: '99.00', ageDays: 16,
      images: img('shoes-chelsea-boots', text('Brown suede Chelsea boots',
        "מגפי צ'לסי מזמש חום",
        'حذاء تشيلسي من الشمواه البني')) },
    { slug: 'shoes-running-trainers', categoryId: cat.shoes, brand: 'Trailform',
      name: text('Cushioned Running Trainers',
        'נעלי ריצה מרופדות',
        'حذاء جري مبطّن'),
      description: text('Lightweight trainers with responsive cushioning.',
        'נעלי ספורט קלות עם ריפוד מגיב.',
        'حذاء رياضي خفيف الوزن بتوسيد سريع الاستجابة.'),
      basePrice: '109.90', ageDays: 8,
      images: img('shoes-running-trainers', text('Grey running trainers',
        'נעלי ריצה אפורות',
        'حذاء جري رمادي')) },
    { slug: 'shoes-leather-sandals', categoryId: cat.shoes, brand: null,
      name: text('Leather Strap Sandals',
        'סנדלי רצועות מעור',
        'صندل بأحزمة جلدية'),
      description: text('Flat sandals with adjustable leather straps.',
        'סנדלים שטוחים עם רצועות עור מתכווננות.',
        'صندل مسطّح بأحزمة جلدية قابلة للتعديل.'),
      basePrice: '45.00', ageDays: 30,
      images: [] },
    { slug: 'shoes-canvas-slip-ons', categoryId: cat.shoes, brand: 'Stride',
      name: text('Canvas Slip-Ons',
        'נעלי סליפ-און מקנבס',
        'حذاء قماشي بدون رباط'),
      description: text('Easy canvas slip-on shoes.',
        'נעלי קנבס נוחות ללא שרוכים.',
        'حذاء قماشي مريح يُلبس بسهولة دون رباط.'),
      basePrice: '39.90', ageDays: 45,
      images: img('shoes-canvas-slip-ons', text('Navy canvas slip-on shoes',
        'נעלי סליפ-און מקנבס בכחול נייבי',
        'حذاء قماشي بدون رباط باللون الكحلي')) },

    { slug: 'acc-leather-belt', categoryId: cat.accessories, brand: 'Northline',
      name: text('Leather Belt',
        'חגורת עור',
        'حزام جلدي'),
      description: text('Full-grain leather belt with a brushed metal buckle.',
        'חגורה מעור מלא עם אבזם ממתכת מוברשת.',
        'حزام من الجلد الطبيعي الكامل بإبزيم من المعدن المصقول بالفرشاة.'),
      basePrice: '34.90', ageDays: 5,
      images: img('acc-leather-belt', text('Brown leather belt with buckle',
        'חגורת עור חומה עם אבזם',
        'حزام جلدي بني بإبزيم')) },
    { slug: 'acc-wool-beanie', categoryId: cat.accessories, brand: null,
      name: text('Wool Beanie',
        'כובע גרב מצמר',
        'قبعة صوفية'),
      description: text('Ribbed wool beanie.',
        'כובע גרב מצמר בסריגת ריב.',
        'قبعة صوفية محبوكة ومضلّعة.'),
      basePrice: '19.90', salePrice: '14.90', ageDays: 12,
      images: img('acc-wool-beanie', text('Grey ribbed wool beanie',
        'כובע גרב מצמר בסריגת ריב באפור',
        'قبعة صوفية مضلّعة باللون الرمادي')) },
    { slug: 'acc-canvas-tote-bag', categoryId: cat.accessories, brand: 'Indigo & Co',
      name: text('Canvas Tote Bag',
        'תיק טוט מקנבס',
        'حقيبة توت قماشية'),
      description: text('Sturdy canvas tote with inner pocket.',
        'תיק טוט חזק מקנבס עם כיס פנימי.',
        'حقيبة توت متينة من القماش مع جيب داخلي.'),
      basePrice: '24.90', ageDays: 20,
      images: [] },
    { slug: 'acc-silk-scarf', categoryId: cat.accessories, brand: 'Maison Lila',
      name: text('Printed Silk Scarf',
        'צעיף משי מודפס',
        'وشاح حريري مطبوع'),
      description: text('Square silk scarf with an abstract print.',
        'צעיף משי מרובע בהדפס מופשט.',
        'وشاح حريري مربّع بنقشة تجريدية.'),
      basePrice: '39.00', featured: true, ageDays: 7,
      images: img('acc-silk-scarf', text('Printed silk scarf folded',
        'צעיף משי מודפס מקופל',
        'وشاح حريري مطبوع مطوي')) },
    { slug: 'acc-classic-sunglasses', categoryId: cat.accessories, brand: 'Atelier Grey',
      name: text('Classic Sunglasses',
        'משקפי שמש קלאסיים',
        'نظارة شمسية كلاسيكية'),
      description: text('Acetate frame sunglasses with UV400 lenses.',
        'משקפי שמש עם מסגרת אצטט ועדשות UV400.',
        'نظارة شمسية بإطار من الأسيتات وعدسات UV400.'),
      basePrice: '59.00', ageDays: 25,
      images: img('acc-classic-sunglasses', text('Black acetate sunglasses',
        'משקפי שמש מאצטט שחור',
        'نظارة شمسية من الأسيتات الأسود')) },
  ].map(product);

  db.products.insertMany(products);

  db.categories.createIndex({ slug: 1 }, { unique: true, name: 'uk_categories_slug' });
  db.products.createIndex({ slug: 1 }, { unique: true, name: 'uk_products_slug' });
  db.products.createIndex({ categoryId: 1, active: 1, createdAt: -1 }, { name: 'ix_products_category_active_created' });
  db.products.createIndex({ featured: 1, active: 1 }, { name: 'ix_products_featured_active' });

  print(`[seed] clothing_store seeded: ${db.categories.countDocuments({})} categories ` +
    `(${db.categories.countDocuments({ active: true })} active), ` +
    `${db.products.countDocuments({})} products ` +
    `(${db.products.countDocuments({ active: true })} active, ${db.products.countDocuments({ featured: true })} featured).`);
}

let colorImagesUpdated = 0;
Object.entries(colorTaggedImages).forEach(([slug, images]) => {
  colorImagesUpdated += db.products.updateOne(
    { slug: slug, 'images.color': { $exists: false } },
    { $set: { images: images, updatedAt: new Date() } },
  ).modifiedCount;
});
print(`[seed] color-tagged product images: ${colorImagesUpdated} products updated, ` +
  `${db.products.countDocuments({ 'images.color': { $exists: true } })} products have color-tagged images.`);

if (db.product_variants.countDocuments({}) === 0) {
  const variantCreatedAt = new Date(Date.now() - 30 * 24 * 60 * 60 * 1000);
  const variantUpdatedAt = new Date(Date.now() - 2 * 24 * 60 * 60 * 1000);
  const apparelSizes = ['S', 'M', 'L', 'XL', 'XXL'];
  const shoeSizes = ['40', '41', '42', '43', '44', '45'];
  const noSize = [null];
  const variantColor = (code, hexCode) => ({ code: code, name: colorNames[code], hexCode: hexCode });

  const variantDefinitions = [
    { slug: 'men-classic-oxford-shirt', code: 'MEN-OXF', sizes: apparelSizes, colors: [
      { skuCode: 'BLU', color: variantColor('light-blue', '#9DB9D8'), stock: [6, 14, 0, 9, 3] },
      { skuCode: 'WHT', color: variantColor('white', '#FFFFFF'), stock: [4, 0, 11, null, null] },
    ] },
    { slug: 'men-slim-chino-trousers', code: 'MEN-CHN', sizes: apparelSizes, colors: [
      { skuCode: 'BEI', color: variantColor('beige', '#D8C3A5'), stock: [5, 18, 12, 0, null] },
      { skuCode: 'NVY', color: variantColor('navy', '#1F2A44'), stock: [null, 7, 0, 6, 2], inactiveSizes: ['XXL'] },
    ] },
    { slug: 'men-wool-blend-overcoat', code: 'MEN-OVC', sizes: apparelSizes, colors: [
      { skuCode: 'CHR', color: variantColor('charcoal', '#36454F'), stock: [2, 5, 0, 3, null] },
    ] },
    { slug: 'men-essential-crew-tee', code: 'MEN-TEE', sizes: apparelSizes, colors: [
      { skuCode: 'BLK', color: variantColor('black', '#111111'), stock: [20, 25, 17, 0, 8] },
      { skuCode: 'WHT', color: variantColor('white', '#FFFFFF'), stock: [15, 0, 22, 10, null] },
    ] },
    { slug: 'men-lightweight-performance-hooded-windbreaker-jacket-with-packable-pocket', code: 'MEN-WND',
      sizes: apparelSizes, colors: [
        { skuCode: 'OLV', color: variantColor('olive', '#708238'), stock: [0, 4, 7, 0, 1] },
      ] },
    { slug: 'men-retired-denim-vest', code: 'MEN-VST', sizes: apparelSizes, colors: [
      { skuCode: 'WBL', color: variantColor('washed-blue', '#6F8FAF'), stock: [3, 2, 0, null, null] },
    ] },
    { slug: 'women-floral-midi-dress', code: 'WMN-DRS', sizes: apparelSizes, colors: [
      { skuCode: 'FLR', color: variantColor('floral-print', null), stock: [7, 0, 5, 2, null] },
    ] },
    { slug: 'women-cable-knit-sweater', code: 'WMN-SWT', sizes: apparelSizes, colors: [
      { skuCode: 'CRM', color: variantColor('cream', '#F3E9D2'), stock: [8, 12, 0, 4, 1] },
      { skuCode: 'GRY', color: variantColor('grey', '#9E9E9E'), stock: [null, 6, 3, 0, null] },
    ] },
    { slug: 'women-high-rise-straight-jeans', code: 'WMN-JNS', sizes: apparelSizes, colors: [
      { skuCode: 'MBL', color: variantColor('mid-blue', '#5B7DB1'), stock: [9, 0, 13, 5, 0] },
    ] },
    { slug: 'women-silk-blend-blouse', code: 'WMN-BLS', sizes: apparelSizes, colors: [
      { skuCode: 'IVR', color: variantColor('ivory', '#FFFFF0'), stock: [4, 6, 2, null, null] },
      { skuCode: 'BLK', color: variantColor('black', '#111111'), stock: [0, 3, 5, 1, null] },
    ] },
    { slug: 'women-belted-trench-coat', code: 'WMN-TRC', sizes: apparelSizes, colors: [
      { skuCode: 'CML', color: variantColor('camel', '#C19A6B'), stock: [3, 0, 4, 2, 0] },
    ] },
    { slug: 'women-ribbed-tank-top', code: 'WMN-TNK', sizes: apparelSizes, colors: [
      { skuCode: 'WHT', color: variantColor('white', '#FFFFFF'), stock: [21, 25, 14, 6, 0] },
      { skuCode: 'BLK', color: variantColor('black', '#111111'), stock: [12, 0, 9, null, null] },
    ] },
    { slug: 'shoes-white-leather-sneakers', code: 'SHO-SNK', sizes: shoeSizes, colors: [
      { skuCode: 'WHT', color: variantColor('white', '#FFFFFF'), stock: [3, 8, 0, 12, 5, 0] },
    ] },
    { slug: 'shoes-chelsea-boots', code: 'SHO-CHB', sizes: shoeSizes, colors: [
      { skuCode: 'BRN', color: variantColor('brown-suede', '#7B4B2A'), stock: [0, 2, 4, 0, 3, 1] },
    ] },
    { slug: 'shoes-running-trainers', code: 'SHO-RUN', sizes: shoeSizes, colors: [
      { skuCode: 'GRY', color: variantColor('grey', '#8A8D91'), stock: [6, 10, 7, 0, 4, 2] },
      { skuCode: 'BLK', color: variantColor('black', '#111111'), stock: [null, 5, 0, 3, null, null] },
    ] },
    { slug: 'shoes-leather-sandals', code: 'SHO-SND', sizes: shoeSizes, colors: [
      { skuCode: 'TAN', color: variantColor('tan', '#C68E5B'), stock: [4, 0, 6, 5, 0, null] },
    ] },
    { slug: 'shoes-canvas-slip-ons', code: 'SHO-SLP', sizes: shoeSizes, colors: [
      { skuCode: 'NVY', color: variantColor('navy', '#1F2A44'), stock: [0, 0, 0, 0, 0, 0] },
    ] },
    { slug: 'acc-classic-sunglasses', code: 'ACC-SUN', sizes: noSize, colors: [
      { skuCode: 'BLK', color: variantColor('black', '#111111'), stock: [14] },
      { skuCode: 'TRT', color: variantColor('tortoiseshell', '#8B5A2B'), stock: [0] },
    ] },
    { slug: 'acc-wool-beanie', code: 'ACC-BNE', sizes: noSize, colors: [
      { skuCode: 'GRY', color: variantColor('grey', '#808080'), stock: [19] },
      { skuCode: 'NVY', color: variantColor('navy', '#1F2A44'), stock: [7] },
    ] },
    { slug: 'acc-leather-belt', code: 'ACC-BLT', sizes: ['S', 'M', 'L'], colors: [
      { skuCode: null, color: null, stock: [5, 0, 9] },
    ] },
    { slug: 'acc-silk-scarf', code: 'ACC-SCF', sizes: noSize, colors: [
      { skuCode: null, color: null, stock: [6] },
    ] },
    { slug: 'acc-canvas-tote-bag', code: 'ACC-TOT', sizes: noSize, colors: [
      { skuCode: null, color: null, stock: [11] },
    ] },
  ];

  const variantSku = (code, colorSkuCode, size) =>
    [code, colorSkuCode, size].filter((part) => part !== null).join('-') +
    (colorSkuCode === null && size === null ? '-ONE' : '');

  const productVariants = [];
  const missingSlugs = [];
  variantDefinitions.forEach((definition) => {
    const variantProduct = db.products.findOne({ slug: definition.slug }, { _id: 1 });
    if (variantProduct === null) {
      missingSlugs.push(definition.slug);
      return;
    }
    definition.colors.forEach((colorEntry, colorIndex) => {
      definition.sizes.forEach((size, sizeIndex) => {
        const stockQuantity = colorEntry.stock[sizeIndex];
        if (stockQuantity === null || stockQuantity === undefined) {
          return;
        }
        productVariants.push({
          _id: ObjectId(),
          productId: variantProduct._id,
          sku: variantSku(definition.code, colorEntry.skuCode, size),
          size: size,
          color: colorEntry.color,
          stockQuantity: NumberInt(stockQuantity),
          active: !(colorEntry.inactiveSizes || []).includes(size),
          displayOrder: NumberInt(sizeIndex * 10 + colorIndex),
          createdAt: variantCreatedAt,
          updatedAt: variantUpdatedAt,
        });
      });
    });
  });

  if (productVariants.length > 0) {
    db.product_variants.insertMany(productVariants);
  }
  db.product_variants.createIndex({ sku: 1 }, { unique: true, name: 'uk_product_variants_sku' });
  db.product_variants.createIndex({ productId: 1, active: 1, displayOrder: 1 },
    { name: 'ix_product_variants_product_active_order' });
  print(`[seed] product variants seeded: ${db.product_variants.countDocuments({})} variants ` +
    `(${db.product_variants.countDocuments({ active: true })} active, ` +
    `${db.product_variants.countDocuments({ stockQuantity: { $gt: 0 } })} in stock) ` +
    `for ${new Set(productVariants.map((variant) => variant.productId.toHexString())).size} products` +
    (missingSlugs.length > 0 ? `; skipped missing products: ${missingSlugs.join(', ')}.` : '.'));
}

db.users.createIndex({ email: 1 }, { unique: true, name: 'uk_users_email' });
const localAdminEmail = 'admin@local.test';
if (db.users.countDocuments({ email: localAdminEmail }) === 0) {
  const localAdminCreatedAt = new Date();
  db.users.insertOne({
    _id: ObjectId(),
    email: localAdminEmail,
    passwordHash: '$2y$12$GReUchyf9FuxzrC7qH7boObryHqyqZFr8PXq27Kyib3.MPo9tWJHi',
    role: 'ADMIN',
    active: true,
    createdAt: localAdminCreatedAt,
    updatedAt: localAdminCreatedAt,
  });
  print(`[seed] local admin user seeded: ${localAdminEmail}.`);
}
