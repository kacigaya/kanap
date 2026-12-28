package app.kanap.data.model

enum class SortBy(val sortString: String) {
    NAME("SortName"),
    IMDB_RATING("CommunityRating"),
    PARENTAL_RATING("CriticRating"),
    DATE_ADDED("DateCreated"),
    DATE_PLAYED("DatePlayed"),
    RELEASE_DATE("PremiereDate"),
    SERIES_DATE_PLAYED("SeriesDatePlayed");

    companion object {
        fun fromString(string: String): SortBy = entries.find { it.name == string } ?: NAME
    }
}

enum class SortOrder(val sortString: String) {
    ASCENDING("Ascending"),
    DESCENDING("Descending");

    companion object {
        fun fromString(string: String): SortOrder = entries.find { it.name == string } ?: ASCENDING
    }
}
