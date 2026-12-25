-- Phase 2.6: richer dish data.
--   emoji     = used to draw placeholder art until a real photo exists
--   image_url = path of a real photo (NULL means "use the placeholder")
--   details   = a longer "what exactly is this dish" paragraph for the dish page
ALTER TABLE menu_items ADD COLUMN emoji     VARCHAR(10);
ALTER TABLE menu_items ADD COLUMN image_url VARCHAR(255);
ALTER TABLE menu_items ADD COLUMN details   VARCHAR(1000);

UPDATE menu_items m
SET emoji = v.emoji, details = v.details
FROM (VALUES
    ('Garlic Bread',        '🥖', 'Slices of ciabatta toasted until crisp and brushed with melted garlic butter and fresh parsley. Warm, buttery and savoury, it is the classic thing to share while you wait for your main.'),
    ('Bruschetta',          '🍅', 'An Italian starter of grilled rustic bread topped with chopped ripe tomato, basil, garlic and olive oil. Fresh, light and slightly tangy, with a crunchy base.'),
    ('Caesar Salad',        '🥗', 'Crisp romaine lettuce tossed in a creamy, savoury dressing with parmesan shavings and crunchy croutons. Cool, salty and satisfying without being heavy.'),
    ('Tomato Soup',         '🍲', 'A smooth soup of slow-cooked tomatoes and basil finished with a swirl of cream. Warm, gently sweet and comforting, especially on a cold day.'),
    ('Crispy Calamari',     '🦑', 'Tender rings of squid in a light, crunchy coating, served with a lemony garlic mayonnaise. Salty and crisp outside, soft inside, with a bright citrus bite.'),
    ('Mozzarella Sticks',   '🧀', 'Sticks of mozzarella coated in breadcrumbs and fried until golden, served with warm tomato dipping sauce. Crunchy outside with a stretchy, melted centre.'),
    ('Margherita',          '🍕', 'The original Neapolitan pizza: tomato sauce, fresh mozzarella and basil on a thin, chewy crust. Simple, mild and creamy, with a fresh herby finish.'),
    ('Pepperoni',           '🍕', 'A crowd favourite topped with tomato, melted mozzarella and slices of spicy cured pepperoni that crisp at the edges. Savoury, smoky and mildly spicy.'),
    ('Quattro Formaggi',    '🧀', 'Four cheeses (mozzarella, gorgonzola, parmesan and fontina) melted together on a tomato-free base. Rich, salty and creamy, with a sharp blue-cheese kick.'),
    ('BBQ Chicken',         '🍗', 'Grilled chicken, thin red onion and a sweet-smoky barbecue sauce over melted mozzarella. Sweet, tangy and smoky all at once.'),
    ('Veggie Supreme',      '🫑', 'A colourful pizza loaded with peppers, mushrooms, olives, onion and sweetcorn on tomato and mozzarella. Fresh, juicy and lightly sweet, with plenty of texture.'),
    ('Diavola',             '🌶️', 'The spicy one: hot salami, chili flakes and mozzarella on a tomato base. Fiery, savoury and bold. Not for the faint-hearted.'),
    ('Spaghetti Carbonara', '🍝', 'Roman pasta of spaghetti with crisp pancetta, egg yolk, pecorino cheese and plenty of black pepper, made without cream. Rich, salty and silky.'),
    ('Penne Arrabbiata',    '🌶️', 'Penne tossed in a fiery tomato sauce of garlic and red chili ("arrabbiata" means angry). Tangy, spicy and vegetarian.'),
    ('Lasagne al Forno',    '🍝', 'Sheets of pasta layered with slow-cooked beef ragu, creamy bechamel and parmesan, then baked until bubbling. Hearty, rich and deeply comforting.'),
    ('Fettuccine Alfredo',  '🍝', 'Ribbon pasta in a velvety sauce of butter, cream and parmesan. Mild, creamy and indulgent; you can add grilled chicken on request.'),
    ('Pesto Gnocchi',       '🌿', 'Soft potato dumplings in a bright basil pesto with pine nuts and parmesan. Herby, nutty and pillowy.'),
    ('Seafood Linguine',    '🦐', 'Linguine with prawns, mussels and clams in a white wine and garlic sauce. Light, briny and fragrant, with a hint of chili.'),
    ('Grilled Salmon',      '🐟', 'A salmon fillet grilled until the skin is crisp, served with lemon butter and seasonal vegetables. Rich, flaky and fresh, and a lighter main.'),
    ('Chicken Parmigiana',  '🍗', 'A crumbed chicken breast fried golden, topped with tomato sauce and melted mozzarella. Crunchy, cheesy and tangy.'),
    ('Ribeye Steak',        '🥩', 'A 300 g ribeye steak, well marbled and grilled to order, served with fries and a peppercorn sauce. Juicy, rich and robust. A proper meat dish.'),
    ('Mushroom Risotto',    '🍄', 'Creamy Arborio rice slowly cooked with wild mushrooms, white wine and parmesan. Earthy, savoury and comforting.'),
    ('Beef Burger',         '🍔', 'A juicy beef patty with melted cheddar, pickles and our house sauce in a toasted bun, served with fries. Hearty, savoury and a little tangy.'),
    ('Vegetable Curry',     '🍛', 'Chickpeas and seasonal vegetables simmered in a coconut curry sauce with warm spices, served with rice. Fragrant, mildly spicy and creamy.'),
    ('Tiramisu',            '🍰', 'The classic Italian dessert: coffee-soaked sponge layered with sweet mascarpone cream and dusted with cocoa. Light, creamy and gently bitter-sweet.'),
    ('Chocolate Lava Cake', '🍫', 'A warm chocolate cake with a molten centre that flows when you cut it. Intensely chocolatey and very sweet. Perfect for a sugar rush.'),
    ('Panna Cotta',         '🍮', 'A silky Italian set cream flavoured with vanilla, served with sharp berry compote. Smooth, cool and delicately sweet.'),
    ('New York Cheesecake', '🍰', 'Dense, creamy baked cheesecake on a buttery biscuit base with strawberry sauce. Rich, sweet and slightly tangy.'),
    ('Gelato Trio',         '🍨', 'Three scoops of Italian ice cream: vanilla, chocolate and pistachio. Cold, sweet and refreshing, with a nutty finish.'),
    ('Sparkling Water',     '💧', 'A 500 ml bottle of chilled sparkling mineral water. Crisp, clean and refreshing; it cleanses the palate between courses.'),
    ('Cola',                '🥤', 'A chilled 330 ml can of classic cola. Sweet, fizzy and caramel-flavoured.'),
    ('Fresh Lemonade',      '🍋', 'Freshly squeezed lemons with mint and sugar syrup, served over ice. Sharp, sweet, cooling and very refreshing.'),
    ('Orange Juice',        '🍊', 'Oranges squeezed to order, with nothing added. Bright, naturally sweet and tangy.'),
    ('Espresso',            '☕', 'A double shot of strong Italian-style coffee. Bold, bitter and aromatic, with a golden crema.'),
    ('Cappuccino',          '☕', 'Espresso topped with steamed milk and a thick layer of foam. Smooth, creamy and mildly bitter.'),
    ('Iced Tea',            '🧋', 'House-brewed black tea infused with peach and served over ice. Cool, lightly sweet and fruity.')
) AS v (name, emoji, details)
WHERE m.name = v.name;
