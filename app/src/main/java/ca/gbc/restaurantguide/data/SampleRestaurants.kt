package ca.gbc.restaurantguide.data

import ca.gbc.restaurantguide.model.Restaurant

/**
 * Real Toronto restaurants written into the database the first time the app is installed
 * (see AppDatabase). After that, the user's own data is what the app shows.
 */
val SAMPLE_RESTAURANTS = listOf(
    Restaurant(
        name = "Sansotei Ramen", address = "179 Dundas St W, Toronto, ON M5G 1C7",
        phones = listOf("647-748-3833"),
        description = "Ramen restaurant on Dundas Street West, downtown Toronto.",
        tags = listOf("Japanese", "Ramen"), rating = 4.5f
    ),
    Restaurant(
        name = "Ramen Isshin", address = "421 College St, Toronto, ON M5T 1T1",
        phones = listOf("416-367-4013"),
        description = "Ramen restaurant on College Street, near Kensington Market.",
        tags = listOf("Japanese", "Ramen"), rating = 4f
    ),
    Restaurant(
        name = "Shawarma Wrap & Roll", address = "519 Yonge St, Toronto, ON M4Y 1Y3",
        phones = listOf("416-929-9727"),
        description = "Shawarma wraps and rolls on Yonge Street.",
        tags = listOf("Middle Eastern", "Takeout"), rating = 4f
    ),
    Restaurant(
        name = "Mars Uptown Diner", address = "2363 Yonge St, Toronto, ON M4P 2C8",
        phones = listOf("416-322-7111"),
        description = "Diner on Yonge Street in Toronto's Uptown area.",
        tags = listOf("Diner", "Canadian"), rating = 3.5f
    ),
    Restaurant(
        name = "Regency Restaurant", address = "1423 Gerrard St E, Toronto, ON M4L 1Z7",
        phones = listOf("416-778-7366"),
        description = "Restaurant on Gerrard Street East in the Gerrard India Bazaar area.",
        tags = listOf("Indian", "Restaurant"), rating = 3.5f
    )
)
