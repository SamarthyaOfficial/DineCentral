-- Seed data: 2 branches, 6 categories, 36 items. Runs automatically on a fresh database.

INSERT INTO branches (name, address, phone) VALUES
    ('DineCentral Downtown', '12 Market Street',   '+1 555 0100'),
    ('DineCentral Riverside', '88 Riverside Avenue', '+1 555 0200');

INSERT INTO categories (slug, name, emoji, sort_order) VALUES
    ('starters', 'Starters', '🥗', 1),
    ('pizza',    'Pizza',    '🍕', 2),
    ('pasta',    'Pasta',    '🍝', 3),
    ('mains',    'Mains',    '🍖', 4),
    ('desserts', 'Desserts', '🍰', 5),
    ('drinks',   'Drinks',   '🥤', 6);

-- Items reference their category by slug so we don't depend on generated ids.
INSERT INTO menu_items (category_id, name, description, price, vegetarian)
SELECT c.id, v.name, v.description, v.price, v.vegetarian
FROM (VALUES
    -- Starters
    ('starters', 'Garlic Bread',        'Toasted ciabatta with garlic butter and parsley.',            4.50, TRUE),
    ('starters', 'Bruschetta',          'Grilled bread, tomato, basil and olive oil.',                 6.00, TRUE),
    ('starters', 'Caesar Salad',        'Romaine, parmesan, croutons and classic dressing.',           8.50, FALSE),
    ('starters', 'Tomato Soup',         'Slow-cooked tomato and basil soup with a cream swirl.',       6.50, TRUE),
    ('starters', 'Crispy Calamari',     'Lightly fried squid with lemon aioli.',                       9.50, FALSE),
    ('starters', 'Mozzarella Sticks',   'Breaded mozzarella with marinara dip.',                       7.00, TRUE),
    -- Pizza
    ('pizza', 'Margherita',             'Tomato, fresh mozzarella and basil.',                        10.50, TRUE),
    ('pizza', 'Pepperoni',              'Tomato, mozzarella and spicy pepperoni.',                    12.50, FALSE),
    ('pizza', 'Quattro Formaggi',       'Mozzarella, gorgonzola, parmesan and fontina.',              13.50, TRUE),
    ('pizza', 'BBQ Chicken',            'Grilled chicken, red onion and smoky BBQ sauce.',            13.00, FALSE),
    ('pizza', 'Veggie Supreme',         'Peppers, mushrooms, olives, onion and sweetcorn.',           12.00, TRUE),
    ('pizza', 'Diavola',                'Spicy salami, chili flakes and mozzarella.',                 13.00, FALSE),
    -- Pasta
    ('pasta', 'Spaghetti Carbonara',    'Pancetta, egg yolk, pecorino and black pepper.',             12.50, FALSE),
    ('pasta', 'Penne Arrabbiata',       'Spicy tomato sauce with garlic and chili.',                  10.50, TRUE),
    ('pasta', 'Lasagne al Forno',       'Layers of beef ragù, béchamel and parmesan.',                13.50, FALSE),
    ('pasta', 'Fettuccine Alfredo',     'Creamy parmesan sauce, optional grilled chicken.',           12.00, TRUE),
    ('pasta', 'Pesto Gnocchi',          'Potato gnocchi with basil pesto and pine nuts.',             11.50, TRUE),
    ('pasta', 'Seafood Linguine',       'Prawns, mussels and clams in white wine garlic sauce.',      15.50, FALSE),
    -- Mains
    ('mains', 'Grilled Salmon',         'Salmon fillet with lemon butter and seasonal vegetables.',   17.50, FALSE),
    ('mains', 'Chicken Parmigiana',     'Crumbed chicken, tomato sauce and melted mozzarella.',       15.00, FALSE),
    ('mains', 'Ribeye Steak',           '300g ribeye, fries and peppercorn sauce.',                   24.00, FALSE),
    ('mains', 'Mushroom Risotto',       'Arborio rice, wild mushrooms and parmesan.',                 13.50, TRUE),
    ('mains', 'Beef Burger',            'Beef patty, cheddar, pickles and house sauce, with fries.',  14.00, FALSE),
    ('mains', 'Vegetable Curry',        'Chickpeas and vegetables in coconut curry, with rice.',      12.50, TRUE),
    -- Desserts
    ('desserts', 'Tiramisu',            'Espresso-soaked sponge with mascarpone cream.',               6.50, TRUE),
    ('desserts', 'Chocolate Lava Cake', 'Warm chocolate cake with a molten centre.',                   7.00, TRUE),
    ('desserts', 'Panna Cotta',         'Vanilla cream with berry compote.',                           6.00, TRUE),
    ('desserts', 'New York Cheesecake', 'Baked cheesecake with strawberry sauce.',                     6.50, TRUE),
    ('desserts', 'Gelato Trio',         'Three scoops: vanilla, chocolate, pistachio.',                5.50, TRUE),
    -- Drinks
    ('drinks', 'Sparkling Water',       '500ml bottle.',                                               2.50, TRUE),
    ('drinks', 'Cola',                  '330ml can.',                                                  2.50, TRUE),
    ('drinks', 'Fresh Lemonade',        'Squeezed lemons, mint and sugar syrup.',                      3.50, TRUE),
    ('drinks', 'Orange Juice',          'Freshly squeezed.',                                           3.75, TRUE),
    ('drinks', 'Espresso',              'Double shot.',                                                2.75, TRUE),
    ('drinks', 'Cappuccino',            'Espresso with steamed milk foam.',                            3.50, TRUE),
    ('drinks', 'Iced Tea',              'House-brewed peach iced tea.',                                3.25, TRUE)
) AS v (slug, name, description, price, vegetarian)
JOIN categories c ON c.slug = v.slug;
