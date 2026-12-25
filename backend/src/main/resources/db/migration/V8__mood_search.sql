-- Phase 3: "mood" search.
--   taste_tags         = a few plain taste words per dish ("spicy,tangy,crispy"), used for matching and for explaining WHY a dish matched
--   embedding          = the dish's coordinates on the "map of meanings" (384 numbers), filled in by the app at startup
--   embedded_text_hash = fingerprint of the text we embedded, so the app re-embeds a dish only when its text changes

CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE menu_items ADD COLUMN taste_tags         VARCHAR(255);
ALTER TABLE menu_items ADD COLUMN embedding          vector(384);
ALTER TABLE menu_items ADD COLUMN embedded_text_hash VARCHAR(64);

-- HNSW index: lets Postgres find "nearest" vectors quickly instead of comparing against every
-- row. With 36 dishes it makes no difference, but it is the right structure for a big menu.
CREATE INDEX idx_menu_items_embedding ON menu_items USING hnsw (embedding vector_cosine_ops);

UPDATE menu_items m
SET taste_tags = v.tags
FROM (VALUES
    ('Garlic Bread',        'savory,garlicky,buttery,crispy,warm'),
    ('Bruschetta',          'fresh,tangy,light,herby,crunchy'),
    ('Caesar Salad',        'fresh,creamy,salty,crunchy,light'),
    ('Tomato Soup',         'warm,comfort,tangy,creamy,light'),
    ('Crispy Calamari',     'crispy,fried,salty,tangy,seafood'),
    ('Mozzarella Sticks',   'cheesy,crispy,fried,comfort,indulgent'),
    ('Margherita',          'cheesy,mild,herby,comfort'),
    ('Pepperoni',           'spicy,savory,cheesy,smoky'),
    ('Quattro Formaggi',    'cheesy,rich,creamy,salty,indulgent'),
    ('BBQ Chicken',         'smoky,sweet,tangy,savory'),
    ('Veggie Supreme',      'fresh,savory,light,cheesy'),
    ('Diavola',             'spicy,fiery,savory,cheesy'),
    ('Spaghetti Carbonara', 'creamy,rich,salty,peppery,indulgent'),
    ('Penne Arrabbiata',    'spicy,fiery,tangy,garlicky'),
    ('Lasagne al Forno',    'hearty,rich,cheesy,comfort,savory'),
    ('Fettuccine Alfredo',  'creamy,rich,mild,cheesy,indulgent'),
    ('Pesto Gnocchi',       'herby,nutty,fresh,soft'),
    ('Seafood Linguine',    'seafood,light,garlicky,briny,fresh'),
    ('Grilled Salmon',      'fresh,light,buttery,seafood,lemony'),
    ('Chicken Parmigiana',  'crispy,cheesy,tangy,hearty,comfort'),
    ('Ribeye Steak',        'hearty,rich,juicy,smoky,peppery'),
    ('Mushroom Risotto',    'earthy,creamy,comfort,savory'),
    ('Beef Burger',         'hearty,juicy,savory,tangy,comfort'),
    ('Vegetable Curry',     'spicy,aromatic,creamy,warm,comfort'),
    ('Tiramisu',            'sweet,creamy,coffee,light,dessert'),
    ('Chocolate Lava Cake', 'sweet,chocolatey,rich,sugar-rush,indulgent,dessert,warm'),
    ('Panna Cotta',         'sweet,creamy,smooth,light,dessert,fruity'),
    ('New York Cheesecake', 'sweet,creamy,rich,tangy,dessert'),
    ('Gelato Trio',         'sweet,cold,refreshing,sugar-rush,dessert,nutty'),
    ('Sparkling Water',     'refreshing,cold,fizzy,light,plain'),
    ('Cola',                'sweet,fizzy,cold,sugar-rush,caffeinated'),
    ('Fresh Lemonade',      'tangy,sweet,refreshing,cold,citrus,zesty'),
    ('Orange Juice',        'sweet,tangy,refreshing,cold,citrus,fruity'),
    ('Espresso',            'bitter,strong,warm,coffee,caffeinated'),
    ('Cappuccino',          'creamy,coffee,warm,mild,caffeinated'),
    ('Iced Tea',            'refreshing,cold,fruity,sweet,light')
) AS v (name, tags)
WHERE m.name = v.name;
