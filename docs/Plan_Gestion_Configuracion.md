<h1 align="center" style="font-size: 30px; font-weight: bold;">
  THIEF KING  -  PLAN DE GESTIÓN DE LA CONFIGURACIÓN
</h1>

<br>

**ÍNDICE**
- [**1. INTRODUCCIÓN**](#1-introducción)
- [**2. ELEMENTOS CONFIGURABLES**](#2-elementos-configurables)
- [**3. HERRAMIENTAS A UTILIZAR**](#3-herramientas-a-utilizar)
- [**4. CONTROL y POLÍTICA DE VERSIONADO**](#4-control-y-política-de-versionado)
  - [**4.1. Características, tareas y actividades**](#41-características-tareas-y-actividades)
  - [**4.3. Control del tiempo**](#43-control-del-tiempo)
  - [**4.4. Versionado de Código Fuente en Git y GitHub**](#44-versionado-de-código-fuente-en-git-y-github)
  - [**4.5. Solicitudes de cambio (Issues y Pull Requests)**](#45-solicitudes-de-cambio-issues-y-pull-requests)
- [**5. ESTRATEGIA DE RAMAS**](#5-estrategia-de-ramas)
- [**6. ESTÁNDARES DE CODIFICACIÓN**](#6-estándares-de-codificación)
  - [**6.1. Java (Backend)**](#61-java-backend)
      - [**1. Nombrado**](#1-nombrado)
      - [**2. Indentación y espaciado**](#2-indentación-y-espaciado)
      - [**3. Comentarios y JavaDoc**](#3-comentarios-y-javadoc)
      - [**4. Manejo de excepciones**](#4-manejo-de-excepciones)
      - [**5. Uso de modificadores de acceso**](#5-uso-de-modificadores-de-acceso)
  - [**6.2. TypeScript (Frontend)**](#62-typescript-frontend)
      - [**1. Nombrado**](#1-nombrado-1)
      - [**2. Uso de `let` y `const`**](#2-uso-de-let-y-const)
      - [**3. Tipado explícito**](#3-tipado-explícito)
      - [**4. Formato y espaciado**](#4-formato-y-espaciado)
      - [**5. Manejo de promesas**](#5-manejo-de-promesas)
- [**8. CONCLUSIÓN**](#8-conclusión)

<br>

---

**Histórico de Modificaciones**

| Fecha        | Versión  | Realizada por                    | Descripción de los cambios                                        |
| ------------ | -------- | -------------------------------- | ----------------------------------------------------------------- |
| 04/01/2026   | v1.0     | Ambos miembros del equipo        | Elaboración del documento                                         |
| 25/04/2026   | v1.1     | Alberto        | 3. Herramientas a utilizar: Adición de la herramienta Github Project; 4.2. HU, tareas y actividades: Adición descripción Github Project                |



<br>

<!-- \newpage -->

<br>


# **1. INTRODUCCIÓN**

Este plan contiene la información sobre cómo el equipo de trabajo realizará el seguimiento y control del cambio durante el desarrollo del proyecto, además de cómo se llevará a cabo el control de versiones a lo largo del mismo.

<br>

# **2. ELEMENTOS CONFIGURABLES**

Los elementos configurables del proyecto incluyen aquellos artefactos y entregables que pueden estar sujetos a modificaciones durante el desarrollo. Cada uno de estos elementos tendrá un identificador único y se someterá a control de versiones.

1. **Características (Features)**: define las funcionalidades principales del sistema.

2. **Código fuente**: código del producto software, sujeto a control de versiones.

3. **Tareas**: las fechas y condiciones para la entrega de los principales entregables de cada Sprint también serán elementos configurables.

<br>

<!-- \newpage -->

# **3. HERRAMIENTAS A UTILIZAR**

| Tecnología        | Elementos Configurables  | Descripción                                           |
| ----------------- | ------------------------ | ----------------------------------------------------- |
| [Clockify](https://clockify.me)          | Tareas                   | Seguimiento del tiempo de trabajo por actividad.      |
| [Git](https://git-scm.com)               | Código fuente            | Control de versiones del código fuente.               |
| [GitHub](https://github.com)            | Código fuente, Hitos, HU | Gestión del desarrollo colaborativo.                  |
| [Draw.io](https://app.diagrams.net)  | Requisitos, HU           | Elaboración de diagramas de clases / UML.             |
| [GitHub Project](https://github.com/orgs/Proyecto-ISPP/projects/2)    | Hitos, requisitos, HU    | Herramienta ágil para gestión de proyectos.           |

<br>

<!-- \newpage -->


# **4. CONTROL y POLÍTICA DE VERSIONADO**

## **4.1. Características, tareas y actividades**

Cada característica tiene un identificador único asignado tras su creación.

A la hora de crear nuevas tareas en *GitHub Project* en base a las características, se deberá usar un nombre descriptivo y breve, similar al título de la feature asociada. Como esta tarea estará asociada a una Issue de GitHub irá acompañada de un código de la Issue(#XX), ayudando a identificarla.

La nomenclatura a seguir para las distintas características será el siguiente:

| **Categoría**                                                                        | **Código** |
| ------------------------------------------------------------------------------------ | ---------- |
| Característica (X = Número de sección; YYY = Número de característica)                                                                      | CX.YYY     |

## **4.3.  Control del tiempo**
*Clockify* no tiene control de versiones explícito, pero el seguimiento se realiza registrando las entradas de tiempo y las tareas completadas para cada miembro del equipo siguiendo la misma nomenclatura que las tareas del *GitHub Project*.

Las tareas se numeran en orden cronológico y deben incluir un identificador único en el formato `CX.YYY`.

Se excluyen de esta nomenclatura las tareas de las fases de Inicio y Planificación. Todas
las tareas deberán estar asignadas a un proyecto de Clockify previamente creado. Esto ayudará a evaluar mejor el desempeño y el tiempo empleado en las tareas. Los proyectos son: `Desarrollo / Documentación / Reuniones`.

## **4.4. Versionado de Código Fuente en Git y GitHub**

***Estructura de Ramas***
- **`main`** → Producción

- **`develop`** → Desarrollo

- **`feature/CX.YYY-nueva_funcionalidad`** → Funcionalidades nuevas

- **`hotfix/corrección`** → Correcciones urgentes


***Versionado semántico***

***X.y.z***

- **X - Versión mayor**: Cambios mayores, rompe la compatibilidad de la API, la versión inicial será 0.y.z, la versión 1.0.0 definirá la primera API pública.

- **y - Versión menor**: Cambios menores, no rompen la compatibilidad de la API, incluyen nuevas funcionalidades y mejoras, puede incluir parches.

- **z - Parche**: Eliminación de bugs, no rompen la compatibilidad de la API, sólo cambios internos para arreglar comportamientos incorrectos.

- **Reglas de versionado**: Cuando la versión mayor sea incrementada se resetean las demás, cuando se incremente la versión menor, se resetea el parche. Seguramente se hagan de manera automática usando un workflow.

***Commits (Conventional Commits)***
La política de nombrado de commits se ajustará a las directrices de *Conventional Commits*, siendo el cuerpo de estos **siempre en ESPAÑOL**:

```
<tipo>: <descripción breve>
[opcional] Cuerpo detallado del mensaje
[opcional] Pie de mensaje (referencias a tickets, breaking changes, etc.)
    El <tipo> especifica la naturaleza del cambio realizado. Los tipos más comunes incluyen:
    - feat: Una nueva funcionalidad.
    - fix: Corrección de errores.
    - docs: Cambios en la documentación (no relacionados con el código).
    - style: Cambios que no afectan la lógica del código (formato, espacios en blanco, etc.).
    - refactor: Cambios en el código que no corrigen errores ni añaden funcionalidades.
    - test: Adición o modificación de pruebas.
```

La **descripción** debe ser concisa y clara, expresando en una sola línea el propósito del commit. Se recomienda utilizar el modo imperativo (por ejemplo, "add...”, "fix...”) y evitar el uso de mayúsculas al inicio, salvo para nombres propios.

El **cuerpo** se utiliza para detallar el contexto del cambio, explicar el por qué detrás del commit, y describir cualquier implicación importante.

El **pie** del mensaje puede incluir:
- Referencias a tickets o tareas: Refs #123.
- Cambios significativos (breaking changes): BREAKING CHANGE: seguido de una descripción del cambio.

<br>

***Ejemplo de mensaje de commit***

```
feat: Añadir funcionalidad de login

Se ha añadido la funcionalidad de login a la aplicación para que los usuarios puedan acceder a ella.
```

## **4.5. Solicitudes de cambio (Issues y Pull Requests)**

No se necesitará de un cuerpo en las pull request, solamente seguir el siguiente esquema en el nombre:

Feature CX.YYY: Descripción breve de la funcionalidad.

<br>


<!-- \newpage -->


# **5. ESTRATEGIA DE RAMAS**

La estrategia de ramas se basa en **Git Flow** con algunas modificaciones para garantizar un desarrollo ágil y seguro.

**Desarrollo de ramas que añadan funcionalidad:**  
  1. Crear una rama `feature/` desde `develop`.
  2. Desarrollar la funcionalidad en la rama creada.
  3. Hacer Pull Request antes de fusionar con `develop`.

**Preparación de releases**
  - Se realizará una vez terminada la fase de desarrollo de cada iteración, en caso de que sea posible.

**Arreglar bugs en producción**
  1. Crear una rama de hotfix desde `main`.
  2. Corregir el error.
  3. Fusionar la rama de hotfix con `main` y `develop`.

<br>

<!-- \newpage -->

# **6. ESTÁNDARES DE CODIFICACIÓN**

Para garantizar la consistencia, legibilidad y mantenibilidad del código, seguiremos estándares de codificación reconocidos en la industria para Java (backend) y JavaScript (frontend). A continuación, se detallan las prácticas recomendadas y ejemplos ilustrativos.

## **6.1. Python (Backend)**

# **6. ESTÁNDARES DE CODIFICACIÓN**

Para garantizar la consistencia, legibilidad y mantenibilidad del código, seguiremos estándares de codificación reconocidos en la industria para Java en el backend y TypeScript en el frontend.

## **6.1. Java (Backend)**

#### **1. Nombrado**

- **Positivo**:

```java
// Variables y métodos en camelCase
String userName = "John";

public BigDecimal calculateTotalPrice(List<Item> items) {
    return BigDecimal.ZERO;
}

// Constantes en UPPER_CASE
public static final int MAX_CONNECTIONS = 100;

// Clases en PascalCase
public class UserService {
}
```

- **Negativo**:

```java
// Variables en UPPER_CASE, no recomendado
String USER_NAME = "John";

// Métodos en snake_case, no recomendado
public BigDecimal calculate_total_price(List<Item> items) {
    return BigDecimal.ZERO;
}

// Constantes en camelCase, no recomendado
public static final int maxConnections = 100;
```

#### **2. Indentación y espaciado**

- **Positivo**:

```java
// Usar 4 espacios para la indentación
public void greet(String name) {
    if (name != null && !name.isBlank()) {
        System.out.println("Hello, " + name + "!");
    } else {
        System.out.println("Hello, World!");
    }
}
```

- **Negativo**:

```java
// Usar tabulaciones o formato inconsistente, no recomendado
public void greet(String name) {
  if (name != null) {
    System.out.println("Hello, " + name + "!");
  } else {
    System.out.println("Hello, World!");
  }
}
```

#### **3. Comentarios y JavaDoc**

- **Positivo**:

```java
/**
 * Suma dos números y devuelve el resultado.
 *
 * @param a primer número
 * @param b segundo número
 * @return suma de a y b
 */
public int add(int a, int b) {
    return a + b;
}

// Comentario para explicar una decisión concreta
int retryCount = 0; // número de reintentos realizados
```

- **Negativo**:

```java
// Sin JavaDoc cuando el método forma parte de una API pública
public int add(int a, int b) {
    return a + b;
}

// Comentarios innecesarios o redundantes
int counter = 0; // asigna 0 a counter
```

#### **4. Manejo de excepciones**

- **Positivo**:

```java
try {
    int result = 10 / divisor;
    System.out.println(result);
} catch (ArithmeticException exception) {
    System.err.println("Error al dividir: " + exception.getMessage());
}
```

- **Negativo**:

```java
try {
    int result = 10 / divisor;
    System.out.println(result);
} catch (Exception exception) {
    System.err.println("Ocurrió un error");
}
```

#### **5. Uso de modificadores de acceso**

- **Positivo**:

```java
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User findUserById(Long id) {
        return userRepository.findById(id);
    }
}
```

- **Negativo**:

```java
public class UserService {

    public UserRepository userRepository;

    public User findUserById(Long id) {
        return userRepository.findById(id);
    }
}
```

---

## **6.2. TypeScript (Frontend)**

#### **1. Nombrado**

- **Positivo**:

```typescript
// Variables y funciones en camelCase
const userName = "John";

function calculateTotalPrice(items: Item[]): number {
    return 0;
}

// Constantes en UPPER_CASE
const MAX_CONNECTIONS = 100;

// Interfaces y tipos en PascalCase
interface UserProfile {
    id: number;
    name: string;
}
```

- **Negativo**:

```typescript
// Variables en snake_case, no recomendado
const user_name = "John";

// Funciones en snake_case, no recomendado
function calculate_total_price(items: Item[]): number {
    return 0;
}

// Constantes en camelCase, no recomendado
const maxConnections = 100;
```

#### **2. Uso de `let` y `const`**

- **Positivo**:

```typescript
// Usar const para valores que no cambian
const PI = 3.1416;

// Usar let para valores que pueden cambiar
let counter = 0;
counter += 1;
```

- **Negativo**:

```typescript
// Usar var, no recomendado
var counter = 0;

// Usar let para constantes, no recomendado
let PI = 3.1416;
```

#### **3. Tipado explícito**

- **Positivo**:

```typescript
interface Product {
    id: number;
    name: string;
    price: number;
}

function getProductName(product: Product): string {
    return product.name;
}
```

- **Negativo**:

```typescript
// Uso de any sin justificación, no recomendado
function getProductName(product: any): any {
    return product.name;
}
```

#### **4. Formato y espaciado**

- **Positivo**:

```typescript
function greet(name: string): void {
    if (name) {
        console.log(`Hello, ${name}!`);
    } else {
        console.log("Hello, World!");
    }
}
```

- **Negativo**:

```typescript
function greet(name:string):void{
if(name){
console.log(`Hello, ${name}!`);
}else{
console.log("Hello, World!");
}}
```

#### **5. Manejo de promesas**

- **Positivo**:

```typescript
async function fetchData(): Promise<void> {
    try {
        const response = await fetch("https://api.example.com/data");

        if (!response.ok) {
            throw new Error(`HTTP error: ${response.status}`);
        }

        const data: unknown = await response.json();
        console.log(data);
    } catch (error) {
        console.error("Error fetching data:", error);
    }
}
```

- **Negativo**:

```typescript
// Uso excesivo de then/catch, no recomendado
fetch("https://api.example.com/data")
    .then(response => response.json())
    .then(data => console.log(data))
    .catch(error => console.error("Error fetching data:", error));
```

Todos estos ejemplos son una muestra de los más importantes que tendremos en cuenta (que quiere decir que no tenemos en cuenta el estandar al 100%), es responsabilidad de cada miembro del grupo adherirse a los estándares de código para garantizar un trabajo correcto.

<br>

# **8. CONCLUSIÓN**
Este documento define las políticas de gestión de configuración del proyecto **THIEF KING**. Es crucial que estas buenas prácticas sean aplicadas por todos los miembros del equipo a lo largo de todo el proyecto para procurar un orden, trazabilidad y, en resumen, una buena calidad en el desarrollo y resultado del producto.

<br>