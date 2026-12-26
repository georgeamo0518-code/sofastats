
const BASE = "https://api.sofascore.com/api/v1";

module.exports = async (req, res) => {
  if (req.method !== "GET") {
    return res.status(405).json({ error: "Método não permitido" });
  }

  const path = req.query.path;

  if (!path || typeof path !== "string" || !path.startsWith("/")) {
    return res.status(400).json({ error: "Caminho inválido" });
  }

  if (path.includes("..") || path.includes("://")) {
    return res.status(400).json({ error: "Caminho não permitido" });
  }

  try {
    const response = await fetch(BASE + path, {
      headers: {
        "User-Agent": "SofaScore/25.1.0 (Android)",
        "Accept": "application/json, image/*",
        "Referer": "https://www.sofascore.com/"
      }
    });

    const contentType =
      response.headers.get("content-type") || "application/json";

    const data = Buffer.from(await response.arrayBuffer());

    res.setHeader("Content-Type", contentType);
    res.setHeader("Cache-Control", "s-maxage=15, stale-while-revalidate=30");

    return res.status(response.status).send(data);

  } catch (error) {
    return res.status(502).json({
      error: "Erro ao consultar SofaScore",
      detail: error.message
    });
  }
};
