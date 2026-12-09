package com.cristhferr.api;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

class CartApiTest extends ApiTestBase {
    @Test
    void adicionaProdutoEVerificaNaListagemDoCarrinho() {
        int quantityToAdd = 2;
        int productId = firstCatalogProductNotInCart(quantityToAdd);
        int currentQuantity = currentCartQuantity(productId);
        assertEquals(0, currentQuantity, "O produto de teste deve estar ausente do carrinho.");
        int stockQuantity = productStockQuantity(productId);

        Response addResponse = given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", quantityToAdd
                ))
                .when()
                .post("/cart");

        addResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(201)))
                .contentType("application/json")
                .body("data.id", greaterThan(0));

        int cartItemId = addResponse.jsonPath().getInt("data.id");

        try {
            addResponse.then()
                    .log().ifValidationFails()
                    .body("data.user_id", not(isEmptyOrNullString()))
                    .body("data.product_id", equalTo(productId))
                    .body("data.quantity", equalTo(currentQuantity + quantityToAdd))
                    .body("data.created_at", notNullValue())
                    .body("mensagens", hasItem("Item adicionado ao carrinho com sucesso!"));

            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(200)
                    .contentType("application/json")
                    .body("data.product_id", hasItem(productId))
                    .body(
                            "data.find { it.product_id == " + productId + " }.id",
                            equalTo(cartItemId)
                    )
                    .body(
                            "data.find { it.product_id == " + productId + " }.quantity",
                            equalTo(currentQuantity + quantityToAdd)
                    );

            assertEquals(
                    stockQuantity,
                    productStockQuantity(productId),
                    "Adicionar o produto ao carrinho não deve alterar o estoque."
            );
        } finally {
            if (cartItemId > 0) {
                deleteCartItem(cartItemId);
            }
        }

        assertEquals(
                0,
                currentCartQuantity(productId),
                "O item criado pelo teste deve ser removido do carrinho."
        );
    }

    @Test
    void atualizaQuantidadeDoItemNoCarrinho() {
        int initialQuantity = 1;
        int updatedQuantity = 3;
        int productId = firstCatalogProductNotInCart(updatedQuantity);
        assertEquals(0, currentCartQuantity(productId), "O produto de teste deve estar ausente do carrinho.");
        int stockQuantity = productStockQuantity(productId);

        Response addResponse = given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", initialQuantity
                ))
                .when()
                .post("/cart");

        addResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(201)))
                .contentType("application/json")
                .body("data.id", greaterThan(0));

        int cartItemId = addResponse.jsonPath().getInt("data.id");

        try {
            addResponse.then()
                    .log().ifValidationFails()
                    .body("data.product_id", equalTo(productId))
                    .body("data.quantity", equalTo(initialQuantity));

            given()
                    .spec(api)
                    .pathParam("id", cartItemId)
                    .body(Map.of("quantity", updatedQuantity))
                    .when()
                    .patch("/cart/{id}")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(200)
                    .contentType("application/json")
                    .body("data.id", equalTo(cartItemId))
                    .body("data.product_id", equalTo(productId))
                    .body("data.quantity", equalTo(updatedQuantity));

            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(200)
                    .contentType("application/json")
                    .body(
                            "data.find { it.id == " + cartItemId + " }.quantity",
                            equalTo(updatedQuantity)
                    );

            assertEquals(
                    stockQuantity,
                    productStockQuantity(productId),
                    "Atualizar a quantidade do carrinho não deve alterar o estoque."
            );
        } finally {
            if (cartItemId > 0) {
                cleanupCartItemIfPresent(cartItemId);
            }
        }

        assertEquals(
                0,
                currentCartQuantity(productId),
                "O item criado pelo teste deve ser removido do carrinho."
        );
    }

    @Test
    void removeItemDoCarrinhoEConfirmaAusencia() {
        int quantityToAdd = 1;
        int productId = firstCatalogProductNotInCart(quantityToAdd);
        int stockQuantity = productStockQuantity(productId);

        Response addResponse = given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", quantityToAdd
                ))
                .when()
                .post("/cart");

        int cartItemId = addResponse.jsonPath().getInt("data.id");
        boolean itemDeleted = false;

        try {
            addResponse.then()
                    .log().ifValidationFails()
                    .statusCode(anyOf(equalTo(200), equalTo(201)))
                    .contentType("application/json")
                    .body("data.id", greaterThan(0))
                    .body("data.product_id", equalTo(productId))
                    .body("data.quantity", equalTo(quantityToAdd));

            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(200)
                    .body("data.id", hasItem(cartItemId));

            deleteCartItem(cartItemId);
            itemDeleted = true;

            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(anyOf(equalTo(200), equalTo(404)))
                    .body("data.id", not(hasItem(cartItemId)))
                    .body("data.product_id", not(hasItem(productId)));

            assertEquals(
                    stockQuantity,
                    productStockQuantity(productId),
                    "Remover o item do carrinho não deve alterar o estoque."
            );
        } finally {
            if (cartItemId > 0 && !itemDeleted) {
                cleanupCartItemIfPresent(cartItemId);
            }
        }
    }

    @Test
    void limpaCarrinhoDoUsuario() {
        Response initialCartResponse = given()
                .spec(api)
                .when()
                .get("/cart");

        initialCartResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(404)))
                .contentType("application/json")
                .body("data", notNullValue());

        List<Integer> initialCartItemIds = initialCartResponse.jsonPath()
                .getList("data.id", Integer.class);
        assumeTrue(
                initialCartItemIds == null || initialCartItemIds.isEmpty(),
                "O teste de limpeza total exige um carrinho de teste inicialmente vazio."
        );

        int quantityToAdd = 1;
        int productId = firstCatalogProductNotInCart(quantityToAdd);
        int stockQuantity = productStockQuantity(productId);

        Response addResponse = given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", quantityToAdd
                ))
                .when()
                .post("/cart");

        addResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(201)))
                .contentType("application/json")
                .body("data.id", greaterThan(0));

        int cartItemId = addResponse.jsonPath().getInt("data.id");
        boolean cartVerifiedEmpty = false;

        try {
            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(200)
                    .body("data.size()", equalTo(1))
                    .body("data[0].id", equalTo(cartItemId));

            given()
                    .spec(api)
                    .when()
                    .delete("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(anyOf(equalTo(200), equalTo(204)));

            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(anyOf(equalTo(200), equalTo(404)))
                    .contentType("application/json")
                    .body("data", empty());

            cartVerifiedEmpty = true;
            assertEquals(
                    stockQuantity,
                    productStockQuantity(productId),
                    "Limpar o carrinho não deve alterar o estoque do produto."
            );
        } finally {
            if (cartItemId > 0 && !cartVerifiedEmpty) {
                cleanupCartItemIfPresent(cartItemId);
            }
        }
    }

    @Test
    void rejeitaQuantidadeAcimaDoEstoque() {
        Response productResponse = given()
                .spec(api)
                .queryParam("page", 1)
                .queryParam("limit", 1)
                .when()
                .get("/products");

        productResponse.then()
                .log().ifValidationFails()
                .statusCode(200)
                .contentType("application/json")
                .body("data[0].id", greaterThan(0));

        int productId = productResponse.jsonPath().getInt("data[0].id");
        int stockQuantity = productStockQuantity(productId);
        int currentQuantity = currentCartQuantity(productId);

        given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", stockQuantity + 1
                ))
                .when()
                .post("/cart")
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .contentType("application/json")
                .body("data", nullValue())
                .body("mensagens", hasItem(containsString("Estoque insuficiente")));

        assertEquals(
                currentQuantity,
                currentCartQuantity(productId),
                "A quantidade do produto no carrinho deve permanecer inalterada."
        );

        assertEquals(
                stockQuantity,
                productStockQuantity(productId),
                "O estoque do produto deve permanecer inalterado."
        );
    }

    private int productStockQuantity(int productId) {
        Response productResponse = given()
                .spec(api)
                .pathParam("id", productId)
                .when()
                .get("/products/{id}");

        productResponse.then()
                .log().ifValidationFails()
                .statusCode(200)
                .contentType("application/json")
                .body("data.id", equalTo(productId))
                .body("data.stock_quantity", greaterThan(0));

        return productResponse.jsonPath().getInt("data.stock_quantity");
    }

    private int firstCatalogProductNotInCart(int quantityToAdd) {
        Response cartResponse = given()
                .spec(api)
                .when()
                .get("/cart");

        cartResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(404)))
                .contentType("application/json")
                .body("data", notNullValue());

        List<Integer> cartProductIds = cartResponse.jsonPath()
                .getList("data.product_id", Integer.class);

        Response productsResponse = given()
                .spec(api)
                .queryParam("page", 1)
                .queryParam("limit", 20)
                .when()
                .get("/products");

        productsResponse.then()
                .log().ifValidationFails()
                .statusCode(200)
                .contentType("application/json")
                .body("data", notNullValue());

        List<Integer> productIds = productsResponse.jsonPath()
                .getList("data.id", Integer.class);
        List<Integer> stockQuantities = productsResponse.jsonPath()
                .getList("data.stock_quantity", Integer.class);

        if (productIds == null || stockQuantities == null) {
            throw new IllegalStateException("The product list did not contain product IDs and stock quantities.");
        }

        for (int index = 0; index < productIds.size(); index++) {
            int productId = productIds.get(index);
            if ((cartProductIds == null || !cartProductIds.contains(productId))
                    && stockQuantities.get(index) >= quantityToAdd) {
                return productId;
            }
        }

        throw new IllegalStateException(
                "No product with sufficient stock was found outside the current cart."
        );
    }

    private void deleteCartItem(int cartItemId) {
        given()
                .spec(api)
                .pathParam("id", cartItemId)
                .when()
                .delete("/cart/{id}")
                .then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(204)));
    }

    private void cleanupCartItemIfPresent(int cartItemId) {
        given()
                .spec(api)
                .pathParam("id", cartItemId)
                .when()
                .delete("/cart/{id}")
                .then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(204), equalTo(404)));
    }

    private int currentCartQuantity(int productId) {
        Response cartResponse = given()
                .spec(api)
                .when()
                .get("/cart");

        cartResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(404)))
                .contentType("application/json")
                .body("data", notNullValue());

        List<Integer> cartProductIds = cartResponse.jsonPath()
                .getList("data.product_id", Integer.class);
        List<Integer> cartQuantities = cartResponse.jsonPath()
                .getList("data.quantity", Integer.class);
        int productIndex = cartProductIds == null ? -1 : cartProductIds.indexOf(productId);

        return productIndex >= 0 && cartQuantities != null
                ? cartQuantities.get(productIndex)
                : 0;
    }

    @Test
    void rejeitaProdutoInexistente() {
        int productId = Integer.MAX_VALUE;

        given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", 1
                ))
                .when()
                .post("/cart")
                .then()
                .log().ifValidationFails()
                .statusCode(404)
                .contentType("application/json")
                .body("data", nullValue())
                .body("mensagens", hasItem(containsString("Produto não encontrado")));
    }

    @Test
    void segundaExclusaoDoItemRetornaNotFound() {
        int productId = firstCatalogProductNotInCart(1);

        Response addResponse = given()
                .spec(api)
                .body(Map.of(
                        "product_id", productId,
                        "quantity", 1
                ))
                .when()
                .post("/cart");

        addResponse.then()
                .log().ifValidationFails()
                .statusCode(anyOf(equalTo(200), equalTo(201)))
                .body("data.id", greaterThan(0));

        int cartItemId = addResponse.jsonPath().getInt("data.id");
        boolean itemDeleted = false;

        try {
            deleteCartItem(cartItemId);
            itemDeleted = true;

            given()
                    .spec(api)
                    .pathParam("id", cartItemId)
                    .when()
                    .delete("/cart/{id}")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(404);

            given()
                    .spec(api)
                    .when()
                    .get("/cart")
                    .then()
                    .log().ifValidationFails()
                    .statusCode(anyOf(equalTo(200), equalTo(404)))
                    .body("data.id", not(hasItem(cartItemId)));
        } finally {
            if (cartItemId > 0 && !itemDeleted) {
                cleanupCartItemIfPresent(cartItemId);
            }
        }
    }
}
