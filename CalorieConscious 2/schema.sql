CREATE TABLE IF NOT EXISTS categories (category_id INTEGER PRIMARY KEY, category_name TEXT NOT NULL UNIQUE);
INSERT OR IGNORE INTO categories VALUES (1,'Other'),(2,'Fruit and vegetables'),(3,'Grains'),(4,'Protein'),(5,'Dairy'),(6,'Drinks');
CREATE TABLE IF NOT EXISTS food (id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL, name TEXT NOT NULL CHECK(length(name) BETWEEN 1 AND 200), calories INTEGER NOT NULL CHECK(calories >= 0), category_id INTEGER NOT NULL DEFAULT 1 REFERENCES categories(category_id));
