import { readFile } from "node:fs/promises";
import { createServer } from "node:http";
import { crearSincronizacion, rutaRegistros } from "./registros.mjs";

const catalogo = new URL("../app/src/main/assets/catalogo_dbt.json", import.meta.url);
const rutaCatalogo = "/api/v1/catalogos/dbt";
const host = process.env.HOST || "127.0.0.1";
const port = Number(process.env.PORT || "8080");

const sincronizar = crearSincronizacion(host);

const server = createServer(async (request, response) => {
  response.setHeader("Content-Type", "application/json; charset=utf-8");
  response.setHeader("Cache-Control", "no-store");

  const ruta = request.url?.split("?")[0];
  if (ruta === rutaRegistros) {
    await sincronizar(request, response);
    return;
  }

  if (ruta !== rutaCatalogo) {
    response.writeHead(404).end(JSON.stringify({ error: "Ruta inexistente" }));
    return;
  }

  if (request.method !== "GET") {
    response.writeHead(405, { Allow: "GET" }).end(JSON.stringify({ error: "Método no permitido" }));
    return;
  }

  try {
    const body = await readFile(catalogo);
    response.writeHead(200).end(body);
  } catch (error) {
    console.error("No se pudo leer el catálogo DBT:", error.message);
    response.writeHead(500).end(JSON.stringify({ error: "Catálogo no disponible" }));
  }
});

server.listen(port, host, () => {
  console.log(`DailySync DBT en http://${host}:${port}${rutaCatalogo}`);
});
