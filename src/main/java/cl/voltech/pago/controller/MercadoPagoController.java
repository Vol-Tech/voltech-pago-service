package cl.voltech.pago.controller;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/v1/pago")
@CrossOrigin(origins = "http://localhost:5173")
public class MercadoPagoController {

  record Item(int productoId, int cantidad) {
  }

  record Compra(List<Item> items) {
  }

  record Producto(String nombre, BigDecimal precio) {
  }

  private final RestClient http = RestClient.create();
  private final String token;

  public MercadoPagoController(@Value("${MP_ACCESS_TOKEN}") String token) {
    this.token = token;
  }

  @PostMapping("/preferencia")
  public Map<String, String> crearPreferencia(@RequestBody Compra compra) {
    List<Map<String, Object>> items = new ArrayList<>();

    for (Item item : compra.items()) {
      Producto producto = http.get()
          .uri("http://localhost:8082/api/v1/productos/{id}", item.productoId())
          .retrieve()
          .body(Producto.class);

      items.add(Map.of(
          "title", producto.nombre(),
          "quantity", item.cantidad(),
          "unit_price", producto.precio(),
          "currency_id", "CLP"));
    }

    String tienda = "http://localhost:5173/";
    Map<?, ?> preferencia = http.post()
        .uri("https://api.mercadopago.com/checkout/preferences")
        .header("Authorization", "Bearer " + token)
        .body(Map.of(
            "items", items,
            "back_urls", Map.of("success", tienda, "failure", tienda, "pending", tienda)))
        .retrieve()
        .body(Map.class);

    return Map.of("urlPago", (String) preferencia.get("init_point"));
  }
}