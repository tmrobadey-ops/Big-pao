package com.example.data.model

object BreadPrices {
    const val PAO_FORMA = "Pão de Forma"
    const val PAO_300G = "Pão 300g"
    const val PAO_500G = "Pão 500g"
    const val PAO_1200KG = "Pão 1,200kg"

    val PRODUCTS = listOf(PAO_FORMA, PAO_300G, PAO_500G, PAO_1200KG)

    // Vendas à Vista
    val PRICES_CASH = mapOf(
        PAO_FORMA to 3.40,
        PAO_300G to 4.70,
        PAO_500G to 6.90,
        PAO_1200KG to 10.95
    )

    // Vendas no Boleto
    val PRICES_BOLETO = mapOf(
        PAO_FORMA to 3.55,
        PAO_300G to 4.80,
        PAO_500G to 6.90,
        PAO_1200KG to 10.95
    )

    fun getPrice(product: String, isBoleto: Boolean): Double {
        val priceMap = if (isBoleto) PRICES_BOLETO else PRICES_CASH
        return priceMap[product] ?: 0.0
    }
}
