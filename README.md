# StockCore API

API de inventario con Java 21, Spring Boot 3, Spring Security, JPA y H2 en memoria.

## Capturas

<img width="962" height="898" alt="image" src="https://github.com/user-attachments/assets/9d367d15-d689-4a7a-b813-4c3a32c63626" />
<img width="892" height="907" alt="image" src="https://github.com/user-attachments/assets/7e434573-70a4-4e15-8f21-0ed784712e9a" />


## Arranque

Instala el JDK 21 y ejecuta desde la raíz del proyecto. El Maven Wrapper descarga Maven y las dependencias en la primera ejecución.

```powershell
.\mvnw.cmd spring-boot:run
```

En Linux o macOS usa `./mvnw spring-boot:run`. El servidor escucha en el puerto 8080.

Cada arranque crea 15 productos en tres categorías y dos cuentas de prueba. Puedes entrar con `ana` o `luis`. Ambas usan la contraseña `StockDemo21!`. Las contraseñas se almacenan con BCrypt. Al reiniciar se pierden los cambios y se genera una nueva clave de firma JWT.

## Swagger UI

1. Abre [Swagger UI](http://localhost:8080/swagger-ui.html).
2. En `POST /api/auth/login`, pulsa **Try it out**, introduce `{"username":"ana","password":"StockDemo21!"}` y pulsa **Execute**.
3. Copia el valor de `token`, pulsa **Authorize** y pega el JWT sin el prefijo `Bearer`.
4. Prueba `GET /api/products` o `GET /api/categories`. El token dura una hora.

También puedes crear una cuenta con `POST /api/auth/register` usando el mismo formato. El nombre admite de 3 a 40 letras ASCII, dígitos o guiones bajos. La contraseña requiere al menos 8 caracteres y admite hasta 72 bytes UTF-8.

## Tres peticiones con curl

Ejecuta los ejemplos en orden en una segunda terminal de PowerShell.

### Obtener el token

```powershell
$token = ('{"username":"ana","password":"StockDemo21!"}' | curl.exe -sS -H 'Content-Type: application/json' --data-binary '@-' http://localhost:8080/api/auth/login | ConvertFrom-Json).token
```

### Filtrar productos

```powershell
curl.exe -H "Authorization: Bearer $token" "http://localhost:8080/api/products?categoryId=1&minPrice=5&maxPrice=20&page=0&size=3&sort=price,desc"
```

### Retirar dos unidades del producto 1

```powershell
'{"delta":-2}' | curl.exe -X PATCH -H "Authorization: Bearer $token" -H 'Content-Type: application/json' --data-binary '@-' http://localhost:8080/api/products/1/stock
```

Un delta positivo suma unidades. Si la salida supera el stock disponible, la API devuelve 409 y conserva el stock.

## Inventario

Los recursos `/api/products` y `/api/categories` admiten GET y POST en la colección, y GET, PUT y DELETE en `/{id}`. Para crear o sustituir una categoría envía `{"name":"Papelería"}`. Para un producto envía `{"name":"Lápiz","price":1.50,"stock":12,"categoryId":1}`. PUT sustituye también el stock. Una categoría con productos asociados no se puede eliminar.

La página inicial es 0. El tamaño predeterminado es 20 y el máximo es 100. Puedes ordenar por `id`, `name`, `price` o `stock` con `asc` o `desc`. Los límites de precio son inclusivos.

Los errores devuelven JSON con `code`, `message`, `timestamp` y `errors`. Este último contiene los mensajes de validación por campo.

## Tests

Ejecuta `.\mvnw.cmd test` en Windows o `./mvnw test` en Linux y macOS. Las pruebas usan Spring Boot, MockMvc y H2.
