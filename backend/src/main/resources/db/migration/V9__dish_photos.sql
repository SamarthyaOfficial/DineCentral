-- Phase 3.5: real dish photographs.
-- Photos live in frontend/public/dishes/<slug>.jpg (640x480, from Wikimedia Commons; credits in
-- frontend/src/data/photoCredits.json and docs/PHOTO_CREDITS.md). If a file is missing or fails to
-- load, the page falls back to the placeholder art, so this is always safe.
UPDATE menu_items m
SET image_url = v.url
FROM (VALUES
    ('Garlic Bread', '/dishes/garlic-bread.jpg'),
    ('Bruschetta', '/dishes/bruschetta.jpg'),
    ('Caesar Salad', '/dishes/caesar-salad.jpg'),
    ('Tomato Soup', '/dishes/tomato-soup.jpg'),
    ('Crispy Calamari', '/dishes/crispy-calamari.jpg'),
    ('Mozzarella Sticks', '/dishes/mozzarella-sticks.jpg'),
    ('Margherita', '/dishes/margherita.jpg'),
    ('Pepperoni', '/dishes/pepperoni.jpg'),
    ('Quattro Formaggi', '/dishes/quattro-formaggi.jpg'),
    ('BBQ Chicken', '/dishes/bbq-chicken.jpg'),
    ('Veggie Supreme', '/dishes/veggie-supreme.jpg'),
    ('Diavola', '/dishes/diavola.jpg'),
    ('Spaghetti Carbonara', '/dishes/spaghetti-carbonara.jpg'),
    ('Penne Arrabbiata', '/dishes/penne-arrabbiata.jpg'),
    ('Lasagne al Forno', '/dishes/lasagne-al-forno.jpg'),
    ('Fettuccine Alfredo', '/dishes/fettuccine-alfredo.jpg'),
    ('Pesto Gnocchi', '/dishes/pesto-gnocchi.jpg'),
    ('Seafood Linguine', '/dishes/seafood-linguine.jpg'),
    ('Grilled Salmon', '/dishes/grilled-salmon.jpg'),
    ('Chicken Parmigiana', '/dishes/chicken-parmigiana.jpg'),
    ('Ribeye Steak', '/dishes/ribeye-steak.jpg'),
    ('Mushroom Risotto', '/dishes/mushroom-risotto.jpg'),
    ('Beef Burger', '/dishes/beef-burger.jpg'),
    ('Vegetable Curry', '/dishes/vegetable-curry.jpg'),
    ('Tiramisu', '/dishes/tiramisu.jpg'),
    ('Chocolate Lava Cake', '/dishes/chocolate-lava-cake.jpg'),
    ('Panna Cotta', '/dishes/panna-cotta.jpg'),
    ('New York Cheesecake', '/dishes/new-york-cheesecake.jpg'),
    ('Gelato Trio', '/dishes/gelato-trio.jpg'),
    ('Sparkling Water', '/dishes/sparkling-water.jpg'),
    ('Cola', '/dishes/cola.jpg'),
    ('Fresh Lemonade', '/dishes/fresh-lemonade.jpg'),
    ('Orange Juice', '/dishes/orange-juice.jpg'),
    ('Espresso', '/dishes/espresso.jpg'),
    ('Cappuccino', '/dishes/cappuccino.jpg'),
    ('Iced Tea', '/dishes/iced-tea.jpg')
) AS v (name, url)
WHERE m.name = v.name;
