package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.MetMuseumRepository
import com.example.data.model.Artwork
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.GoldLeafBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.WarmIvory

@Composable
fun GalleryBrowserDialog(
    artworks: List<Artwork>,
    departments: List<String>,
    currentDepartment: String,
    currentIndex: Int,
    onSelectDepartment: (String) -> Unit,
    onSelectArtwork: (Int) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onClose: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredList = remember(artworks, searchQuery) {
        if (searchQuery.isBlank()) {
            artworks
        } else {
            artworks.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                        it.artistDisplayName.contains(searchQuery, ignoreCase = true) ||
                        it.medium.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkObsidian)
                .testTag("gallery_browser_dialog"),
            color = DarkObsidian
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.browser_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            ),
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.browser_subtitle, filteredList.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.browser_close),
                            tint = WarmIvory,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.browser_search_placeholder), color = MutedSlate) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.browser_search_desc), tint = ChampagneGold) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.browser_clear_search), tint = MutedSlate)
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory,
                            focusedContainerColor = SurfaceGlass,
                            unfocusedContainerColor = SurfaceGlass
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(departments) { dept ->
                        val isSelected = dept == currentDepartment
                        var chipFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .onFocusChanged { chipFocused = it.isFocused }
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    when {
                                        isSelected -> ChampagneGold
                                        chipFocused -> ChampagneGold.copy(alpha = 0.22f)
                                        else -> SurfaceGlass
                                    }
                                )
                                .border(
                                    width = if (chipFocused) 2.dp else 1.dp,
                                    color = if (isSelected || chipFocused) ChampagneGold else DarkBorder,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable { onSelectDepartment(dept) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = dept,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected || chipFocused) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) DarkObsidian else WarmIvory
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceGlass)
                                .border(1.dp, GoldLeafBorder, RoundedCornerShape(18.dp))
                                .padding(horizontal = 32.dp, vertical = 28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    stringResource(R.string.browser_empty, searchQuery)
                                } else {
                                    stringResource(R.string.browser_empty_collection)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = WarmIvory,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { searchQuery = "" },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = DarkObsidian
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.browser_clear_search),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 220.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filteredList, key = { _, art -> art.id }) { index, artwork ->
                            val actualIndex = artworks.indexOfFirst { it.id == artwork.id }
                            val isCurrent = actualIndex == currentIndex
                            var cardFocused by remember { mutableStateOf(false) }
                            val cardScale by animateFloatAsState(
                                targetValue = if (cardFocused) 1.03f else 1.0f,
                                label = "ArtworkCardScale"
                            )
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SurfaceGlass),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .scale(cardScale)
                                    .onFocusChanged { cardFocused = it.isFocused }
                                    .border(
                                        width = if (isCurrent || cardFocused) 2.5.dp else 1.dp,
                                        color = if (isCurrent || cardFocused) ChampagneGold else DarkBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onSelectArtwork(if (actualIndex >= 0) actualIndex else index)
                                        onClose()
                                    }
                                    .testTag("artwork_card_${artwork.id}")
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .background(DarkObsidian),
                                        contentAlignment = Alignment.TopEnd
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(artwork.thumbnailUrl)
                                                .setHeader("User-Agent", MetMuseumRepository.USER_AGENT)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = artwork.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        IconButton(
                                            onClick = { onToggleFavorite(artwork.id) },
                                            modifier = Modifier.padding(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (artwork.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = stringResource(R.string.browser_favorite_desc),
                                                tint = if (artwork.isFavorite) Color(0xFFE53935) else WarmIvory
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = artwork.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 15.sp,
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = WarmIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = artwork.artistDisplayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            color = ChampagneGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                artwork.objectDate.takeIf { it.isNotBlank() },
                                                artwork.medium.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                            color = MutedSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
