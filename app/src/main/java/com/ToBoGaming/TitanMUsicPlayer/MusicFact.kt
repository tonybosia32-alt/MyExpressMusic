package com.ToBoGaming.TitanMUsicPlayer

import com.google.gson.annotations.SerializedName

data class DailyFactsResponse(
    @SerializedName("date") val date: String,
    @SerializedName("stories") val stories: List<MusicStory>
)

data class MusicStory(
    @SerializedName("id") val id: Int,
    @SerializedName("category") val category: String,
    @SerializedName("hook") val hook: String,
    @SerializedName("story") val story: String,
    @SerializedName("bonusFact") val bonusFact: String
)
