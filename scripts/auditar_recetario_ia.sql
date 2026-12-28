-- 0. Integridad referencial (claves foráneas)
PRAGMA foreign_key_check;

-- 1. Resumen de integridad
WITH recipe_ing_counts AS (
    SELECT r.id,
           LOWER(TRIM(COALESCE(r.title, ''))) AS norm_title,
           r.sourceType,
           COUNT(ri.id) AS ing_count
    FROM recipes r
    LEFT JOIN recipe_ingredients ri ON ri.recipeId = r.id
    GROUP BY r.id, norm_title, r.sourceType
),
dup_groups AS (
    SELECT norm_title
    FROM recipe_ing_counts
    WHERE norm_title <> ''
    GROUP BY norm_title
    HAVING COUNT(*) > 1
)
SELECT
    (SELECT COUNT(*) FROM recipes) AS total_recipes,
    (SELECT COUNT(*) FROM recipe_ingredients) AS total_ingredients,
    (SELECT COUNT(*) FROM recipe_ing_counts WHERE ing_count = 0) AS orphan_recipes,
    (SELECT COUNT(*) FROM dup_groups) AS duplicate_title_groups;

-- 2. Recetas huérfanas (sin ingredientes)
SELECT r.id,
       r.title,
       COALESCE(r.sourceType, 'UNKNOWN') AS sourceType,
       COUNT(ri.id) AS ing_count
FROM recipes r
LEFT JOIN recipe_ingredients ri ON ri.recipeId = r.id
GROUP BY r.id, r.title, r.sourceType
HAVING COUNT(ri.id) = 0
ORDER BY r.id ASC;

-- 3. Grupos con título duplicado
SELECT LOWER(TRIM(title)) AS norm_title,
       COUNT(*) AS cnt,
       GROUP_CONCAT(id || ':' || COALESCE(sourceType, 'UNKNOWN'), ' | ') AS recipes_detail
FROM recipes
WHERE TRIM(COALESCE(title, '')) <> ''
GROUP BY LOWER(TRIM(title))
HAVING COUNT(*) > 1
ORDER BY cnt DESC, norm_title ASC;