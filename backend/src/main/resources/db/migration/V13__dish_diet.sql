-- Dietary facts per dish, used by the food assistant to filter dishes for health conditions and allergies.
--
-- IMPORTANT: these values are ESTIMATES written from each dish's name and description, not lab-tested
-- nutrition data or a verified recipe. The app says so wherever it uses them and tells people to confirm
-- allergens with the staff. Scales: 0 = none, 1 = low, 2 = medium, 3 = high.
CREATE TABLE dish_diet (
    menu_item_id BIGINT   PRIMARY KEY REFERENCES menu_items (id),
    spice        INTEGER  NOT NULL CHECK (spice BETWEEN 0 AND 3),
    sugar        INTEGER  NOT NULL CHECK (sugar BETWEEN 0 AND 3),
    salt         INTEGER  NOT NULL CHECK (salt  BETWEEN 0 AND 3),
    fat          INTEGER  NOT NULL CHECK (fat   BETWEEN 0 AND 3),
    fried        BOOLEAN  NOT NULL,
    dairy        BOOLEAN  NOT NULL,
    gluten       BOOLEAN  NOT NULL,
    nuts         BOOLEAN  NOT NULL,
    egg          BOOLEAN  NOT NULL,
    shellfish    BOOLEAN  NOT NULL,
    fish         BOOLEAN  NOT NULL,
    caffeine     BOOLEAN  NOT NULL
);

INSERT INTO dish_diet (menu_item_id, spice, sugar, salt, fat, fried, dairy, gluten, nuts, egg, shellfish, fish, caffeine)
SELECT m.id, v.spice, v.sugar, v.salt, v.fat, v.fried, v.dairy, v.gluten, v.nuts, v.egg, v.shellfish, v.fish, v.caffeine
FROM (VALUES
    -- name,                 spice sugar salt fat  fried  dairy  gluten nuts   egg    shellf fish   caffeine
    ('Garlic Bread',          0, 0, 2, 2, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Bruschetta',            0, 0, 1, 1, FALSE, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Caesar Salad',          0, 0, 2, 2, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, TRUE,  FALSE),
    ('Tomato Soup',           0, 1, 2, 1, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Crispy Calamari',       0, 0, 2, 3, TRUE,  FALSE, TRUE,  FALSE, TRUE,  TRUE,  FALSE, FALSE),
    ('Mozzarella Sticks',     0, 0, 2, 3, TRUE,  TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Margherita',            0, 0, 2, 2, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Pepperoni',             1, 0, 3, 3, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Quattro Formaggi',      0, 0, 3, 3, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('BBQ Chicken',           1, 2, 2, 2, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Veggie Supreme',        0, 0, 2, 2, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Diavola',               3, 0, 3, 3, FALSE, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Spaghetti Carbonara',   1, 0, 3, 3, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Penne Arrabbiata',      3, 0, 2, 1, FALSE, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Lasagne al Forno',      0, 0, 3, 3, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Fettuccine Alfredo',    0, 0, 3, 3, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Pesto Gnocchi',         0, 0, 2, 3, FALSE, TRUE,  TRUE,  TRUE,  TRUE,  FALSE, FALSE, FALSE),
    ('Seafood Linguine',      0, 0, 2, 2, FALSE, FALSE, TRUE,  FALSE, FALSE, TRUE,  FALSE, FALSE),
    ('Grilled Salmon',        0, 0, 1, 2, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, TRUE,  FALSE),
    ('Chicken Parmigiana',    0, 0, 3, 3, TRUE,  TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Ribeye Steak',          1, 0, 2, 3, TRUE,  TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Mushroom Risotto',      0, 0, 2, 2, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Beef Burger',           0, 1, 3, 3, TRUE,  TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Vegetable Curry',       2, 0, 2, 2, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Tiramisu',              0, 3, 0, 3, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, TRUE),
    ('Chocolate Lava Cake',   0, 3, 0, 3, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, TRUE),
    ('Panna Cotta',           0, 2, 0, 3, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('New York Cheesecake',   0, 3, 1, 3, FALSE, TRUE,  TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE),
    ('Gelato Trio',           0, 3, 0, 2, FALSE, TRUE,  FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE),
    ('Sparkling Water',       0, 0, 0, 0, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Cola',                  0, 3, 0, 0, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, TRUE),
    ('Fresh Lemonade',        0, 2, 0, 0, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Orange Juice',          0, 2, 0, 0, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE),
    ('Espresso',              0, 0, 0, 0, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, TRUE),
    ('Cappuccino',            0, 0, 0, 1, FALSE, TRUE,  FALSE, FALSE, FALSE, FALSE, FALSE, TRUE),
    ('Iced Tea',              0, 2, 0, 0, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, FALSE, TRUE)
) AS v (name, spice, sugar, salt, fat, fried, dairy, gluten, nuts, egg, shellfish, fish, caffeine)
JOIN menu_items m ON m.name = v.name;
