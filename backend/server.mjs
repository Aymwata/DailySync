import { abrirCatalogo, rutaCatalogo } from "./dbt.mjs";
import { createServer } from "node:http";
import { crearSincronizacion, rutaRegistros } from "./registros.mjs";

const catalogo = abrirCatalogo();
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

  if (ruta !== rutaCatalogo && !ruta.startsWith(rutaCatalogo + "/")) {
    response.writeHead(404).end(JSON.stringify({ error: "Ruta inexistente" }));
    return;
  }

  await catalogo.atender(request, response);
});

server.on("close", catalogo.cerrar);
server.listen(port, host, () => {
  console.log(`DailySync DBT en http://${host}:${port}${rutaCatalogo}`);
});
