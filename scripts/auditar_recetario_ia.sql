PRAGMA foreign_keys = ON;
.headers on
.mode column

SELECT
    (SELECT COUNT(*) FROM recipes) AS total_recipes,
    (SELECT COUNT(*) FROM recipe_ingredients) AS total_ingredients,
    (SELECT COUNT(*)
     FROM recipes r
     LEFT JOIN recipe_ingredients ri ON ri.recipeId = r.id
     WHERE ri.id IS NULL) AS orphan_recipes,
    (SELECT COUNT(*)
     FROM (
         SELECT LOWER(TRIM(title)) AS norm_title
         FROM recipes
         GROUP BY LOWER(TRIM(title))
         HAVING COUNT(*) > 1
     )) AS duplicate_title_groups;

SELECT r.id, r.title, r.sourceType, COUNT(ri.id) AS ing_count
FROM recipes r
LEFT JOIN recipe_ingredients ri ON ri.recipeId = r.id
GROUP BY r.id, r.title, r.sourceType
HAVING ing_count = 0
ORDER BY r.id ASC;

SELECT LOWER(TRIM(title)) AS norm_title, COUNT(*) AS cnt,
       GROUP_CONCAT(id || ':' || sourceType, ' | ') AS recipes_detail
FROM recipes
GROUP BY LOWER(TRIM(title))
HAVING COUNT(*) > 1
ORDER BY cnt DESC, norm_title ASC;