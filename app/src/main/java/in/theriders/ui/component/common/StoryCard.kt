//package `in`.theriders.ui.component.common
//
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.runtime.Composable
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.draw.clip
//import androidx.compose.ui.graphics.Shape
//import androidx.compose.ui.layout.ContentScale
//import androidx.compose.ui.tooling.preview.Preview
//import androidx.compose.ui.unit.dp
//import coil3.compose.AsyncImage
//import `in`.theriders.ui.model.GroupedStoryUiModel
//
//
//sealed interface StoryCardState {
//    data object Loading: StoryCardState
//    data class Success(
//        val stories: List<GroupedStoryUiModel>
//    ): StoryCardState
//}
//
//@Composable
//fun StoryCard(
//    modifier: Modifier = Modifier,
//
//) {
//    AsyncImage(
//        model = storyImgUrl,
//        contentDescription = storyContentDescription,
//        modifier = Modifier.fillMaxSize(),
//        contentScale = ContentScale.Crop,
//    )
//}
//
//
//@Composable
//private fun Story(
//    modifier: Modifier = Modifier,
//    storyImgUrl: String,
//    storyContentDescription: String? = null,
//    shape: Shape = RoundedCornerShape(4.dp),
//    onClick: () -> Unit
//) {
//    AsyncImage(
//        model = storyImgUrl,
//        contentDescription = storyContentDescription,
//        modifier = Modifier
//            .clip(shape)
//            .fillMaxSize(),
//        contentScale = ContentScale.Crop,
//    )
//}
//
//@Preview
//@Composable
//private fun StoryPreview() {
//
//}