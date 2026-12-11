# 📋 Game Design Document (GDD) - Sudoku JavaFX
**Autor:** Nailin del Valle Ramírez Zambrano
**Fecha:** Diciembre 2026

---

## 1. Concepto Central
> Un juego de lógica donde el jugador debe completar un tablero 9x9 colocando números del 1 al 9, respetando que ninguna fila, columna o bloque 3x3 tenga números repetidos.

---

## 2. Bucle Principal y Mecánicas (Reglas del Sistema)

### **Condición de victoria:**
El jugador gana cuando:
- Todas las 81 celdas están llenas con números del 1-9
- No hay errores (ningún número se repite en su fila, columna o bloque 3x3)
- Todos los valores coinciden con la solución correcta generada

### **Condición de derrota:**
No hay derrota en el sentido tradicional. El jugador puede:
- Cometer errores ilimitados (se marcan en rojo pero no termina el juego)
- Rendirse y ver la solución completa con el botón "Resolver"

### **Controles:**
| Input | Acción |
|-------|--------|
| **Click izquierdo del ratón** | Selecciona una celda en el tablero |
| **Teclas numéricas 1-9** | Coloca el número en la celda seleccionada |
| **Tecla DELETE o BACKSPACE** | Borra el contenido de la celda seleccionada |
| **Flechas (↑↓←→)** | Navega entre celdas sin usar el ratón |
| **Botón "💡 Pista"** | Coloca el valor correcto en la celda seleccionada |
| **Botón "✨ Resolver"** | Rellena automáticamente todo el tablero con la solución |
| **Botón "✔ Comprobar"** | Recalcula y marca visualmente todos los errores |
| **Botón "🎲 Nuevo juego"** | Genera un puzzle nuevo con la dificultad seleccionada |

### **Física y Movimiento:**
- El tablero es estático (sin movimiento de entidades)
- La selección se mueve por casillas discretas (9x9 grid)
- Cada celda mide exactamente 60x60 píxeles
- El tablero completo mide 540x540 píxeles
- No hay gravedad, colisiones ni movimiento continuo

---

## 3. Entidades (Mapeo de Clases)

### **Entidad 1: Cell (Celda)**
**Tipo:** `record` inmutable de Java

```java
public record Cell(int value, boolean fixed, boolean error)