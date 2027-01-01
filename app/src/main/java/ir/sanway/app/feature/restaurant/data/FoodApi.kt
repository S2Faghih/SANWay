package ir.sanway.app.feature.restaurant.data

import ir.sanway.app.feature.cart.domain.CartSnapshot
import ir.sanway.app.feature.restaurant.domain.*
import ir.sanway.app.feature.search.domain.SearchPage
import retrofit2.http.*

data class QuantityRequest(val quantity: Int)

interface FoodApi {
    @GET("search")
    suspend fun search(@Header("Authorization") token: String, @Query("q") query: String, @Query("kind") kind: String, @Query("offset") offset: Int, @Query("limit") limit: Int): SearchPage
    @GET("restaurants/mine")
    suspend fun mine(@Header("Authorization") token: String): MenuSnapshot
    @GET("restaurants/{id}/menu")
    suspend fun menu(@Header("Authorization") token: String, @Path("id") restaurantId: String): MenuSnapshot
    @PUT("restaurants/{id}")
    suspend fun updateRestaurant(@Header("Authorization") token: String, @Path("id") restaurantId: String, @Body draft: RestaurantDraft): MenuSnapshot
    @POST("restaurants/{id}/foods")
    suspend fun addFood(@Header("Authorization") token: String, @Path("id") restaurantId: String, @Body input: FoodInput): MenuSnapshot
    @PUT("restaurants/{id}/foods/{foodId}")
    suspend fun updateFood(@Header("Authorization") token: String, @Path("id") restaurantId: String, @Path("foodId") foodId: String, @Body input: FoodInput): MenuSnapshot
    @DELETE("restaurants/{id}/foods/{foodId}")
    suspend fun deleteFood(@Header("Authorization") token: String, @Path("id") restaurantId: String, @Path("foodId") foodId: String): MenuSnapshot
    @GET("cart")
    suspend fun cart(@Header("Authorization") token: String): CartSnapshot
    @PUT("cart/items/{foodId}")
    suspend fun setQuantity(@Header("Authorization") token: String, @Path("foodId") foodId: String, @Body quantity: QuantityRequest): CartSnapshot
}
