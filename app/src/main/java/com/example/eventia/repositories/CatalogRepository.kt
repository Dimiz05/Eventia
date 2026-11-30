package com.example.eventia.repositories

import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.Venue
import java.time.Instant

interface CatalogRepository {
    suspend fun getEvents(query: String? = null, categoryId: Long? = null): List<Event>
    suspend fun loadEvents(query: String?, categoryId: Long?, refresh: Boolean = false): CatalogEvents
    suspend fun getEvent(id: Long, authenticated: Boolean = false, allowSaved: Boolean = true): Event
    suspend fun getVenues(): List<Venue>
    suspend fun getVenue(id: Long): Venue
    suspend fun getVenueEvents(id: Long): List<Event>
}

data class CatalogEvents(
    val events: List<Event>,
    val availableCategories: List<Category>? = null,
    val lastUpdatedAt: Instant? = null
)
