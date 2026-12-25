-- Borrado seguro exclusivamente de registros de prueba
PRAGMA foreign_keys = ON;
DELETE FROM recetas WHERE esPrueba = 1;
DELETE FROM parametros_maestros WHERE esPrueba = 1;
