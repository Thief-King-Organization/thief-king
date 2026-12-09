Thief King está inspirado en el famoso juego llamado Skull King. Se trata de un juego de cartas que combina reglas sencillas con estrategia. La elección de este se basa en su alta accesibilidad a la hora de establecer las reglas, siendo además lo suficientemente complejo como para suponer un reto fácilmente escalable en el formato digital, al permitir tanto partidas rápidas como sesiones extendidas con mayor táctica.

1. Flujo de trabajo para inciar la aplicación

    1. Arrancas Docker: 
        docker compose up -d
    2. Arrancas backend (requiere JDK 21 y el puerto 8080 libre): 
        cd backend
        ./mvnw spring-boot:run
       Opcional: `export JWT_SECRET="..."` para sobrescribir el secreto de desarrollo
       que viene commiteado en `application.properties`, que no debe usarse fuera de local.
    3. Construyes el frontend:
        cd frontend
        pnpm dev
    4. Arrancas electron:
        cd electron
        pnpm run start