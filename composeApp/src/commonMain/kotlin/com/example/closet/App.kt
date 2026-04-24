package com.example.closet

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.closet.data.AmapLocationResolver
import com.example.closet.data.AmapWeatherDataSource
import com.example.closet.data.DemoBackgroundRemovalProcessor
import com.example.closet.data.DemoGarmentColorClassifier
import com.example.closet.data.DemoGarmentImagePicker
import com.example.closet.data.InMemoryWardrobeRepository
import com.example.closet.domain.image.GarmentImagePicker
import com.example.closet.domain.image.ProcessGarmentImageUseCase
import com.example.closet.ui.PlatformGarmentImage
import com.example.closet.domain.model.ClothingItem
import com.example.closet.domain.model.ClothingType
import com.example.closet.domain.model.ColorTag
import com.example.closet.domain.model.FeedbackType
import com.example.closet.domain.model.GarmentImageSource
import com.example.closet.domain.model.Occasion
import com.example.closet.domain.model.OutfitRecommendation
import com.example.closet.domain.model.Season
import com.example.closet.domain.model.StyleTag
import com.example.closet.domain.model.WeatherInfo
import com.example.closet.domain.recommendation.RuleBasedOutfitRecommender
import com.example.closet.domain.repository.WardrobeRepository
import com.example.closet.domain.weather.WeatherDataSource
import com.example.closet.location.CurrentLocationProvider
import com.example.closet.location.NoopCurrentLocationProvider
import com.example.closet.domain.usecase.AddClothingUseCase
import com.example.closet.domain.usecase.DeleteClosetItemsUseCase
import com.example.closet.domain.usecase.GetClosetItemsUseCase
import com.example.closet.domain.usecase.GetCurrentWeatherUseCase
import com.example.closet.domain.usecase.GetOutfitHistoryUseCase
import com.example.closet.domain.usecase.RecommendOutfitUseCase
import com.example.closet.domain.usecase.SubmitOutfitFeedbackUseCase
import com.example.closet.domain.usecase.ToggleOutfitFavoriteUseCase
import kotlin.random.Random
import kotlinx.coroutines.launch

private enum class MainTab(val label: String) {
    HOME("首页"),
    CLOSET("衣橱"),
    ADD("添加"),
    OUTFIT("搭配"),
    PROFILE("我的")
}

private enum class AddStep(val title: String) {
    PICK_IMAGE("Step 1 选择图片"),
    PREVIEW("Step 2 抠图预览"),
    EDIT_TAGS("Step 3 编辑信息")
}

private data class WeatherCityOption(
    val name: String,
    val code: String,
    val latitude: Double,
    val longitude: Double
)
private val presetWeatherCities = listOf(
    WeatherCityOption("武汉", "420100", 30.4910, 114.4355),
    WeatherCityOption("北京", "110000", 39.9042, 116.4074),
    WeatherCityOption("上海", "310000", 31.2304, 121.4737),
    WeatherCityOption("广州", "440100", 23.1291, 113.2644),
    WeatherCityOption("深圳", "440300", 22.5431, 114.0579),
    WeatherCityOption("杭州", "330100", 30.2741, 120.1551),
    WeatherCityOption("成都", "510100", 30.5728, 104.0668),
    WeatherCityOption("重庆", "500000", 29.5630, 106.5516),
    WeatherCityOption("香港", "810000", 22.3193, 114.1694)
)

private class ClosetStateHolder(
    private val addClothingUseCase: AddClothingUseCase,
    private val getClosetItemsUseCase: GetClosetItemsUseCase,
    private val deleteClosetItemsUseCase: DeleteClosetItemsUseCase,
    private val recommendOutfitUseCase: RecommendOutfitUseCase,
    private val getOutfitHistoryUseCase: GetOutfitHistoryUseCase,
    private val toggleOutfitFavoriteUseCase: ToggleOutfitFavoriteUseCase,
    private val submitOutfitFeedbackUseCase: SubmitOutfitFeedbackUseCase,
    private val getCurrentWeatherUseCase: GetCurrentWeatherUseCase,
    private val processGarmentImageUseCase: ProcessGarmentImageUseCase,
    private val currentLocationProvider: CurrentLocationProvider,
    private val amapLocationResolver: AmapLocationResolver
) {
    var currentTab by mutableStateOf(MainTab.HOME)

    var closetItems by mutableStateOf(emptyList<ClothingItem>())
    var selectedClothingIds by mutableStateOf(setOf<String>())
    var selectedDetailItem by mutableStateOf<ClothingItem?>(null)
    var actionMenuItem by mutableStateOf<ClothingItem?>(null)
    private var itemImageUriById by mutableStateOf(mapOf<String, String>())
    private var editingItemId by mutableStateOf<String?>(null)

    var filterType by mutableStateOf<ClothingType?>(null)
    var filterSeason by mutableStateOf<Season?>(null)
    var filterColor by mutableStateOf<ColorTag?>(null)

    var selectedOccasion by mutableStateOf(Occasion.DAILY)
    var selectedSeason by mutableStateOf(Season.SPRING)

    var weatherInfo by mutableStateOf<WeatherInfo?>(null)
    var weatherError by mutableStateOf<String?>(null)
    var isWeatherLoading by mutableStateOf(false)
    var weatherAutoLocateEnabled by mutableStateOf(true)
    var selectedWeatherCity by mutableStateOf(presetWeatherCities.first { it.code == "330100" })
    var weatherLocatedCityName by mutableStateOf<String?>(null)
    var showOutfitHistory by mutableStateOf(false)

    var currentOutfit by mutableStateOf<OutfitRecommendation?>(null)
    var outfitHistory by mutableStateOf(emptyList<OutfitRecommendation>())

    var addStep by mutableStateOf(AddStep.PICK_IMAGE)
    var addSource by mutableStateOf("")
    var draftName by mutableStateOf("")
    var draftType by mutableStateOf(ClothingType.TOP)
    var draftSeason by mutableStateOf(Season.SPRING)
    var draftColor by mutableStateOf(ColorTag.BLACK)
    var draftStyles by mutableStateOf(setOf(StyleTag.CASUAL))

    var originalImageUri by mutableStateOf("")
    var segmentedImageUri by mutableStateOf("")
    var colorConfidence by mutableStateOf<Int?>(null)
    var imageProcessError by mutableStateOf<String?>(null)
    var isImageProcessing by mutableStateOf(false)

    init {
        refreshCloset()
        refreshRecommendation()
    }

    val filteredClosetItems: List<ClothingItem>
        get() = closetItems.filter { item ->
            (filterType == null || item.type == filterType) &&
                (filterSeason == null || item.season == filterSeason) &&
                (filterColor == null || item.color == filterColor)
        }

    fun useAutoWeatherLocation(enabled: Boolean) {
        weatherAutoLocateEnabled = enabled
    }

    fun selectWeatherCity(option: WeatherCityOption) {
        selectedWeatherCity = option
        weatherAutoLocateEnabled = false
    }

    fun openOutfitHistory() {
        showOutfitHistory = true
    }

    fun closeOutfitHistory() {
        showOutfitHistory = false
    }

    suspend fun refreshWeather() {
        isWeatherLoading = true

        var usedCoordinateFallback = false
        val target = if (weatherAutoLocateEnabled) {
            val coordinate = currentLocationProvider.getCurrentCoordinate()
            println("[Closet] refreshWeather coordinate=$coordinate")
            val resolved = coordinate?.let { amapLocationResolver.resolveCity(it) }
            println("[Closet] refreshWeather resolvedCity=$resolved")
            when {
                resolved != null -> {
                    weatherLocatedCityName = resolved.cityName
                    WeatherCityOption(
                        name = resolved.cityName,
                        code = resolved.cityCode,
                        latitude = coordinate.latitude,
                        longitude = coordinate.longitude
                    )
                }
                coordinate != null -> {
                    val nearest = nearestPresetCity(coordinate.latitude, coordinate.longitude)
                    if (nearest != null) {
                        usedCoordinateFallback = true
                        weatherLocatedCityName = nearest.name
                        nearest
                    } else {
                        weatherLocatedCityName = null
                        selectedWeatherCity
                    }
                }
                else -> {
                    weatherLocatedCityName = null
                    selectedWeatherCity
                }
            }
        } else {
            weatherLocatedCityName = null
            selectedWeatherCity
        }

        println("[Closet] refreshWeather targetCity=${target.name}, code=${target.code}")
        val result = runCatching { getCurrentWeatherUseCase(target.code) }
        result.onSuccess {
            weatherInfo = it
            weatherError = null
            println("[Closet] refreshWeather weatherSuccess city=${it.cityName}")
        }.onFailure {
            weatherError = "天气获取失败，请稍后重试"
            println("[Closet] refreshWeather weatherFailure=${it.message}")
        }

        if (weatherAutoLocateEnabled) {
            if (weatherLocatedCityName == null) {
                println("[Closet] 定位成功，但城市解析失败，已使用手动城市天气")
            } else if (usedCoordinateFallback) {
                println("[Closet] 定位成功，但城市解析失败，已按坐标匹配最近城市天气")
            }
        }

        isWeatherLoading = false
    }

    private fun nearestPresetCity(latitude: Double, longitude: Double): WeatherCityOption? {
        return presetWeatherCities.minByOrNull { city ->
            val latDiff = latitude - city.latitude
            val lngDiff = longitude - city.longitude
            (latDiff * latDiff) + (lngDiff * lngDiff)
        }
    }

    fun refreshCloset() {
        closetItems = getClosetItemsUseCase()
    }

    fun refreshRecommendation() {
        currentOutfit = recommendOutfitUseCase(selectedSeason, selectedOccasion)
        outfitHistory = getOutfitHistoryUseCase(limit = 10)
    }

    fun toggleSelected(itemId: String) {
        selectedClothingIds = if (itemId in selectedClothingIds) {
            selectedClothingIds - itemId
        } else {
            selectedClothingIds + itemId
        }
    }

    fun deleteSelected() {
        if (selectedClothingIds.isEmpty()) return
        deleteClosetItemsUseCase(selectedClothingIds)
        itemImageUriById = itemImageUriById.filterKeys { it !in selectedClothingIds }
        selectedClothingIds = emptySet()
        refreshCloset()
        refreshRecommendation()
    }

    fun deleteItem(itemId: String) {
        deleteClosetItemsUseCase(setOf(itemId))
        itemImageUriById = itemImageUriById - itemId
        if (selectedDetailItem?.id == itemId) {
            selectedDetailItem = null
        }
        if (actionMenuItem?.id == itemId) {
            actionMenuItem = null
        }
        refreshCloset()
        refreshRecommendation()
    }

    suspend fun pickAndProcessImage(source: GarmentImageSource) {
        isImageProcessing = true
        imageProcessError = null

        val processed = processGarmentImageUseCase(source)
        if (processed == null) {
            isImageProcessing = false
            imageProcessError = "图片处理失败，请重试或切换图片来源"
            return
        }

        addSource = source.display()
        originalImageUri = processed.originalUri
        segmentedImageUri = processed.segmentedUri
        draftColor = processed.recognizedColor.color
        colorConfidence = processed.recognizedColor.confidence
        addStep = AddStep.PREVIEW
        isImageProcessing = false
    }

    fun clearImageProcessState() {
        originalImageUri = ""
        segmentedImageUri = ""
        colorConfidence = null
        imageProcessError = null
        isImageProcessing = false
    }

    fun toggleDraftStyle(style: StyleTag) {
        draftStyles = if (style in draftStyles) {
            val remaining = draftStyles - style
            if (remaining.isEmpty()) setOf(StyleTag.CASUAL) else remaining
        } else {
            draftStyles + style
        }
    }

    fun imageUriOf(itemId: String): String? = itemImageUriById[itemId]

    fun openClothingDetail(item: ClothingItem) {
        selectedDetailItem = item
    }

    fun closeClothingDetail() {
        selectedDetailItem = null
    }

    fun openActionMenu(item: ClothingItem) {
        actionMenuItem = item
    }

    fun closeActionMenu() {
        actionMenuItem = null
    }

    fun beginEditClothing(item: ClothingItem) {
        editingItemId = item.id
        draftName = item.name
        draftType = item.type
        draftSeason = item.season
        draftColor = item.color
        draftStyles = if (item.styles.isEmpty()) setOf(StyleTag.CASUAL) else item.styles
        val existingUri = imageUriOf(item.id).orEmpty()
        originalImageUri = existingUri
        segmentedImageUri = existingUri
        colorConfidence = null
        imageProcessError = null
        addSource = if (existingUri.isNotBlank()) "衣橱图片" else ""
        addStep = AddStep.EDIT_TAGS
        currentTab = MainTab.ADD
        actionMenuItem = null
        selectedDetailItem = null
    }

    fun saveDraftClothing() {
        val name = draftName.ifBlank { "${draftSeason.display()}${draftType.display()}" }
        val now = nowMillis()
        val editingId = editingItemId
        val existingItem = editingId?.let { id -> closetItems.firstOrNull { it.id == id } }
        val itemId = editingId ?: "cloth-$now-${Random.nextInt(1000, 9999)}"
        val createdAt = existingItem?.createdAtMillis ?: now

        addClothingUseCase(
            ClothingItem(
                id = itemId,
                name = name,
                type = draftType,
                season = draftSeason,
                color = draftColor,
                styles = draftStyles,
                createdAtMillis = createdAt
            )
        )
        val persistedUri = segmentedImageUri
            .ifBlank { originalImageUri }
            .ifBlank { itemImageUriById[itemId].orEmpty() }
        if (persistedUri.isNotBlank()) {
            itemImageUriById = itemImageUriById + (itemId to persistedUri)
        }

        editingItemId = null
        draftName = ""
        addSource = ""
        addStep = AddStep.PICK_IMAGE
        draftStyles = setOf(StyleTag.CASUAL)
        clearImageProcessState()
        refreshCloset()
        refreshRecommendation()
        currentTab = MainTab.CLOSET
    }

    fun toggleFavoriteCurrentOutfit() {
        val outfit = currentOutfit ?: return
        toggleOutfitFavoriteUseCase(outfit.id, !outfit.favorite)
        outfitHistory = getOutfitHistoryUseCase(limit = 10)
        currentOutfit = outfitHistory.firstOrNull { it.id == outfit.id } ?: outfit.copy(favorite = !outfit.favorite)
    }

    fun feedbackCurrent(type: FeedbackType) {
        val outfit = currentOutfit ?: return
        submitOutfitFeedbackUseCase(outfit.id, type)
        if (type == FeedbackType.DISLIKE) {
            refreshRecommendation()
        }
    }

    companion object {
        fun bootstrap(
            repository: WardrobeRepository? = null,
            weatherDataSource: WeatherDataSource = AmapWeatherDataSource(baseUrl = "http://localhost:8080"),
            imagePicker: GarmentImagePicker = DemoGarmentImagePicker(),
            currentLocationProvider: CurrentLocationProvider = NoopCurrentLocationProvider(),
            amapLocationResolver: AmapLocationResolver = AmapLocationResolver(apiKey = "")
        ): ClosetStateHolder {
            val repo = repository ?: InMemoryWardrobeRepository()
            return ClosetStateHolder(
                addClothingUseCase = AddClothingUseCase(repo),
                getClosetItemsUseCase = GetClosetItemsUseCase(repo),
                deleteClosetItemsUseCase = DeleteClosetItemsUseCase(repo),
                recommendOutfitUseCase = RecommendOutfitUseCase(repo, RuleBasedOutfitRecommender()),
                getOutfitHistoryUseCase = GetOutfitHistoryUseCase(repo),
                toggleOutfitFavoriteUseCase = ToggleOutfitFavoriteUseCase(repo),
                submitOutfitFeedbackUseCase = SubmitOutfitFeedbackUseCase(repo),
                getCurrentWeatherUseCase = GetCurrentWeatherUseCase(weatherDataSource),
                processGarmentImageUseCase = ProcessGarmentImageUseCase(
                    imagePicker = imagePicker,
                    backgroundRemovalProcessor = DemoBackgroundRemovalProcessor(),
                    colorClassifier = DemoGarmentColorClassifier()
                ),
                currentLocationProvider = currentLocationProvider,
                amapLocationResolver = amapLocationResolver
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun App(
    repositoryFactory: (() -> WardrobeRepository)? = null,
    weatherDataSourceFactory: (() -> WeatherDataSource)? = null,
    imagePickerFactory: (() -> GarmentImagePicker)? = null,
    currentLocationProviderFactory: (() -> CurrentLocationProvider)? = null,
    amapLocationResolverFactory: (() -> AmapLocationResolver)? = null
) {
    val state = remember {
        ClosetStateHolder.bootstrap(
            repository = repositoryFactory?.invoke(),
            weatherDataSource = weatherDataSourceFactory?.invoke() ?: AmapWeatherDataSource(baseUrl = "http://localhost:8080"),
            imagePicker = imagePickerFactory?.invoke() ?: DemoGarmentImagePicker(),
            currentLocationProvider = currentLocationProviderFactory?.invoke() ?: NoopCurrentLocationProvider(),
            amapLocationResolver = amapLocationResolverFactory?.invoke() ?: AmapLocationResolver(apiKey = "")
        )
    }
    LaunchedEffect(Unit) {
        state.refreshWeather()
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF7B61FF),
            secondary = Color(0xFFFF8A50),
            background = Color(0xFFF6F6F8),
            surface = Color.White
        )
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = state.currentTab == tab,
                            onClick = { state.currentTab = tab },
                            icon = { Text(if (state.currentTab == tab) "●" else "○") },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.currentTab) {
                    MainTab.HOME -> HomeScreen(state)
                    MainTab.CLOSET -> ClosetScreen(state)
                    MainTab.ADD -> AddScreen(state)
                    MainTab.OUTFIT -> OutfitScreen(state)
                    MainTab.PROFILE -> ProfileScreen(state)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(state: ClosetStateHolder) {
    val scope = rememberCoroutineScope()
    Text("今日穿搭", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE9FF))) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                state.isWeatherLoading -> Text("天气加载中")
                state.weatherError != null -> Text(state.weatherError ?: "天气获取失败", color = Color(0xFFD32F2F))
                state.weatherInfo != null -> {
                    val weather = state.weatherInfo!!
                    Text("${weather.cityName} ${weather.temperatureCelsius}°C ${weather.condition}")
                }
                else -> Text("天气加载中")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = {
                    state.useAutoWeatherLocation(true)
                    scope.launch { state.refreshWeather() }
                }) {
                    Text(if (state.weatherAutoLocateEnabled) "✓ 自动定位" else "自动定位")
                }
                OutlinedButton(onClick = { state.useAutoWeatherLocation(false) }) {
                    Text(if (state.weatherAutoLocateEnabled) "手动选城" else "✓ 手动选城")
                }
                OutlinedButton(onClick = { scope.launch { state.refreshWeather() } }) { Text("刷新") }
            }

            if (!state.weatherAutoLocateEnabled) {
                WeatherCityDropdown(
                    current = state.selectedWeatherCity,
                    onSelect = { city ->
                        state.selectWeatherCity(city)
                        scope.launch { state.refreshWeather() }
                    }
                )
            } else {
                val weatherStatus = state.weatherInfo?.let {
                    "天气状态：${it.condition}，${it.temperatureCelsius}°C"
                } ?: "定位城市：${state.weatherLocatedCityName ?: "未定位"}"
                Text(
                    weatherStatus,
                    color = Color(0xFF666666)
                )
            }
        }
    }

    OutfitCard(state.currentOutfit)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { state.refreshRecommendation() }) { Text("换一套") }
        OutlinedButton(onClick = { state.toggleFavoriteCurrentOutfit() }) {
            Text(if (state.currentOutfit?.favorite == true) "取消收藏" else "保存")
        }
    }
}

@Composable
private fun ClosetScreen(state: ClosetStateHolder) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("我的衣橱", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = { state.currentTab = MainTab.ADD }) { Text("+ 添加衣物") }
    }

    FilterBar(state)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.filteredClosetItems, key = { it.id }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { state.openClothingDetail(item) },
                        onLongClick = { state.openActionMenu(item) }
                    ),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                val imageUri = state.imageUriOf(item.id)
                if (imageUri != null) {
                    PlatformGarmentImage(
                        imageUri = imageUri,
                        contentDescription = item.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colorFromTag(item.color)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(item.type.display(), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    state.selectedDetailItem?.let { detail ->
        AlertDialog(
            onDismissRequest = { state.closeClothingDetail() },
            confirmButton = {
                Button(onClick = { state.closeClothingDetail() }) { Text("关闭") }
            },
            title = { Text(detail.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val detailImageUri = state.imageUriOf(detail.id)
                    if (detailImageUri != null) {
                        PlatformGarmentImage(
                            imageUri = detailImageUri,
                            contentDescription = detail.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text("类型：${detail.type.display()}")
                    Text("季节：${detail.season.display()}")
                    Text("颜色：${detail.color.display()}")
                    Text("风格：${detail.styles.joinToString("/") { it.display() }}")
                }
            }
        )
    }

    state.actionMenuItem?.let { target ->
        AlertDialog(
            onDismissRequest = { state.closeActionMenu() },
            title = { Text("操作菜单") },
            text = { Text(target.name) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        state.beginEditClothing(target)
                        state.closeActionMenu()
                    }) {
                        Text("编辑")
                    }
                    TextButton(onClick = {
                        state.deleteItem(target.id)
                        state.closeActionMenu()
                    }) {
                        Text("删除")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { state.closeActionMenu() }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun AddScreen(state: ClosetStateHolder) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .combinedClickable(
                onClick = { focusManager.clearFocus(force = true) },
                onLongClick = {}
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("添加衣物", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(state.addStep.title, color = MaterialTheme.colorScheme.primary)

        when (state.addStep) {
            AddStep.PICK_IMAGE -> {
                Text("请选择拍照或相册，系统会自动进行抠图与主色识别")
                if (state.imageProcessError != null) {
                    Text(state.imageProcessError!!, color = Color(0xFFD32F2F))
                }
                if (state.isImageProcessing) {
                    Text("图片处理中，请稍候…", color = MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { scope.launch { state.pickAndProcessImage(GarmentImageSource.CAMERA) } }) { Text("拍照") }
                    OutlinedButton(onClick = { scope.launch { state.pickAndProcessImage(GarmentImageSource.ALBUM) } }) { Text("相册") }
                }
            }

            AddStep.PREVIEW -> {
                val previewUri = state.segmentedImageUri.ifBlank { state.originalImageUri }
                if (previewUri.isNotBlank()) {
                    PlatformGarmentImage(
                        imageUri = previewUri,
                        contentDescription = "抠图预览",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFDCD7FF))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFDCD7FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("暂无预览图片", textAlign = TextAlign.Center)
                    }
                }
                if (state.colorConfidence != null) {
                    Text("自动识别颜色：${state.draftColor.display()}（置信度 ${state.colorConfidence}%）")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        state.clearImageProcessState()
                        state.addStep = AddStep.PICK_IMAGE
                    }) { Text("重选图片") }
                    Button(onClick = { state.addStep = AddStep.EDIT_TAGS }) { Text("下一步") }
                }
            }

            AddStep.EDIT_TAGS -> {
                OutlinedTextField(
                    value = state.draftName,
                    onValueChange = { state.draftName = it },
                    label = { Text("名称（可选）") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus(force = true) }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                EnumChips(
                    title = "类型",
                    entries = ClothingType.entries,
                    selected = state.draftType,
                    textOf = { it.display() },
                    onSelect = { state.draftType = it }
                )
                EnumChips(
                    title = "季节",
                    entries = Season.entries,
                    selected = state.draftSeason,
                    textOf = { it.display() },
                    onSelect = { state.draftSeason = it }
                )
                EnumChips(
                    title = "颜色",
                    entries = ColorTag.entries,
                    selected = state.draftColor,
                    textOf = { it.display() },
                    onSelect = { state.draftColor = it }
                )

                EnumMultiChips(
                    title = "风格（可多选）",
                    entries = StyleTag.entries,
                    selected = state.draftStyles,
                    textOf = { it.display() },
                    onToggle = { state.toggleDraftStyle(it) }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        focusManager.clearFocus(force = true)
                        state.addStep = AddStep.PREVIEW
                    }) { Text("上一步") }
                    Button(onClick = {
                        focusManager.clearFocus(force = true)
                        state.saveDraftClothing()
                    }) { Text("保存到衣橱") }
                }
            }
        }
    }
}

@Composable
private fun OutfitScreen(state: ClosetStateHolder) {
    Text("智能搭配", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

    EnumChips(
        title = "场景",
        entries = Occasion.entries,
        selected = state.selectedOccasion,
        textOf = { it.display() },
        onSelect = {
            state.selectedOccasion = it
            state.refreshRecommendation()
        }
    )

    EnumChips(
        title = "季节",
        entries = Season.entries,
        selected = state.selectedSeason,
        textOf = { it.display() },
        onSelect = {
            state.selectedSeason = it
            state.refreshRecommendation()
        }
    )

    OutfitCard(state.currentOutfit)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = { state.refreshRecommendation() }) { Text("换一套") }
        OutlinedButton(onClick = { state.toggleFavoriteCurrentOutfit() }) {
            Text(if (state.currentOutfit?.favorite == true) "取消收藏" else "收藏")
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { state.feedbackCurrent(FeedbackType.LIKE) }) { Text("喜欢") }
        OutlinedButton(onClick = { state.feedbackCurrent(FeedbackType.DISLIKE) }) { Text("不喜欢") }
    }
}

@Composable
private fun ProfileScreen(state: ClosetStateHolder) {
    Text("我的", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AI智能衣橱用户", fontWeight = FontWeight.SemiBold)
            Text("登录状态：匿名离线")
            Text("衣物总数：${state.closetItems.size}")
            Text("历史推荐：${state.outfitHistory.size}")
            Text("已收藏搭配：${state.outfitHistory.count { it.favorite }}")
            OutlinedButton(onClick = { state.openOutfitHistory() }) {
                Text("历史穿搭")
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0E8))) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("路线图", fontWeight = FontWeight.SemiBold)
            Text("• 第二阶段：抠图与颜色识别")
            Text("• 第三阶段：AI推荐优化 + 云同步")
        }
    }

    if (state.showOutfitHistory) {
        AlertDialog(
            onDismissRequest = { state.closeOutfitHistory() },
            confirmButton = {
                Button(onClick = { state.closeOutfitHistory() }) { Text("关闭") }
            },
            title = { Text("历史穿搭") },
            text = {
                if (state.outfitHistory.isEmpty()) {
                    Text("暂无历史穿搭")
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.outfitHistory.size) { index ->
                            val outfit = state.outfitHistory[index]
                            Card(
                                modifier = Modifier.size(width = 220.dp, height = 110.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("${outfit.top.name} + ${outfit.bottom.name}", maxLines = 1)
                                    Text("鞋：${outfit.shoes.name}", maxLines = 1)
                                    Text("得分 ${outfit.score}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun WeatherCityDropdown(
    current: WeatherCityOption,
    onSelect: (WeatherCityOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text("城市：${current.name} ▾")
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            presetWeatherCities.forEach { city ->
                DropdownMenuItem(
                    text = { Text(city.name) },
                    onClick = {
                        onSelect(city)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterBar(state: ClosetStateHolder) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NullableFilterDropdown(
            title = "类型",
            selected = state.filterType,
            entries = ClothingType.entries,
            textOf = { it.display() },
            onSelect = { state.filterType = it },
            modifier = Modifier.weight(1f)
        )
        NullableFilterDropdown(
            title = "季节",
            selected = state.filterSeason,
            entries = Season.entries,
            textOf = { it.display() },
            onSelect = { state.filterSeason = it },
            modifier = Modifier.weight(1f)
        )
        NullableFilterDropdown(
            title = "颜色",
            selected = state.filterColor,
            entries = ColorTag.entries,
            textOf = { it.display() },
            onSelect = { state.filterColor = it },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun <T> NullableFilterDropdown(
    title: String,
    selected: T?,
    entries: List<T>,
    textOf: (T) -> String,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (selected == null) "${title}：全部 ▾" else "${title}：${textOf(selected)} ▾",
                maxLines = 1
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("全部") },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(textOf(entry)) },
                    onClick = {
                        onSelect(entry)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun OutfitCard(outfit: OutfitRecommendation?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        if (outfit == null) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("暂无可推荐搭配")
                Text("请先在“添加”中录入上衣、下装和鞋子。", color = Color(0xFF666666))
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("推荐得分 ${outfit.score}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("上衣：${outfit.top.name}")
                Text("下装：${outfit.bottom.name}")
                Text("鞋子：${outfit.shoes.name}")
                Text(outfit.reason, color = Color(0xFF555555))
                Text(if (outfit.favorite) "★ 已收藏" else "☆ 未收藏")
            }
        }
    }
}

@Composable
private fun <T> EnumChips(
    title: String,
    entries: List<T>,
    selected: T,
    textOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEach { entry ->
                AssistChip(
                    onClick = { onSelect(entry) },
                    label = { Text(textOf(entry)) },
                    trailingIcon = {
                        if (entry == selected) {
                            Text("✓")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun <T> EnumNullableChips(
    title: String,
    entries: List<T>,
    selected: T?,
    textOf: (T) -> String,
    onSelect: (T?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = { onSelect(null) },
                label = { Text("全部") },
                trailingIcon = { if (selected == null) Text("✓") }
            )
            entries.forEach { entry ->
                AssistChip(
                    onClick = { onSelect(entry) },
                    label = { Text(textOf(entry)) },
                    trailingIcon = {
                        if (entry == selected) {
                            Text("✓")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun <T> EnumMultiChips(
    title: String,
    entries: List<T>,
    selected: Set<T>,
    textOf: (T) -> String,
    onToggle: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entries.forEach { entry ->
                AssistChip(
                    onClick = { onToggle(entry) },
                    label = { Text(textOf(entry)) },
                    trailingIcon = { if (entry in selected) Text("✓") }
                )
            }
        }
    }
}

private fun ClothingType.display(): String = when (this) {
    ClothingType.TOP -> "上衣"
    ClothingType.BOTTOM -> "裤子"
    ClothingType.SKIRT -> "裙子"
    ClothingType.SHOES -> "鞋子"
    ClothingType.OUTER -> "外套"
}

private fun Season.display(): String = when (this) {
    Season.SPRING -> "春"
    Season.SUMMER -> "夏"
    Season.AUTUMN -> "秋"
    Season.WINTER -> "冬"
}

private fun ColorTag.display(): String = when (this) {
    ColorTag.BLACK -> "黑"
    ColorTag.WHITE -> "白"
    ColorTag.GRAY -> "灰"
    ColorTag.BLUE -> "蓝"
    ColorTag.GREEN -> "绿"
    ColorTag.RED -> "红"
    ColorTag.ORANGE -> "橙"
    ColorTag.PURPLE -> "紫"
    ColorTag.BROWN -> "棕"
    ColorTag.YELLOW -> "黄"
}

private fun StyleTag.display(): String = when (this) {
    StyleTag.CASUAL -> "休闲"
    StyleTag.COMMUTE -> "通勤"
    StyleTag.SPORT -> "运动"
    StyleTag.STREET -> "街头"
}

private fun Occasion.display(): String = when (this) {
    Occasion.WORK -> "上班"
    Occasion.DAILY -> "日常"
    Occasion.SPORT -> "运动"
}

private fun GarmentImageSource.display(): String = when (this) {
    GarmentImageSource.CAMERA -> "拍照"
    GarmentImageSource.ALBUM -> "相册"
}

private fun colorFromTag(tag: ColorTag): Color = when (tag) {
    ColorTag.BLACK -> Color(0xFF222222)
    ColorTag.WHITE -> Color(0xFFCFCFCF)
    ColorTag.GRAY -> Color(0xFF909090)
    ColorTag.BLUE -> Color(0xFF4F7DFF)
    ColorTag.GREEN -> Color(0xFF4CAF50)
    ColorTag.RED -> Color(0xFFE57373)
    ColorTag.ORANGE -> Color(0xFFFFA74D)
    ColorTag.PURPLE -> Color(0xFF9C7BFF)
    ColorTag.BROWN -> Color(0xFF8D6E63)
    ColorTag.YELLOW -> Color(0xFFF4D35E)
}
