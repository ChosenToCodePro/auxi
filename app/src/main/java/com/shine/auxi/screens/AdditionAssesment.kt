package com.shine.auxi.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shine.auxi.EquationBlock
import com.shine.auxi.NumberList
import com.shine.auxi.ui.theme.BackgroundColor
import com.shine.auxi.ui.theme.TextColor
import kotlinx.coroutines.launch
data class EquationProblem(
    val VariableX : Int,
    val VariableY : Int,
    val Operator : String,
    val TargetAnswer : Int
)
@Composable
fun AdditionAssesment(
    PageCount: Int = 3,
    IsHorizontalScrollEnabled: Boolean = false
){
    val PagerState = rememberPagerState(pageCount = {PageCount})
    val CoroutineScope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor),
        contentAlignment = Alignment.Center
    ) {
        HorizontalPager(
            state = PagerState,
            userScrollEnabled = IsHorizontalScrollEnabled,
            modifier = Modifier.fillMaxSize()
        ) { PageIndex ->
            EquationPage(pageIndex = PageIndex)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    CoroutineScope.launch {
                        if (PagerState.currentPage > 0) {
                            PagerState.animateScrollToPage(PagerState.currentPage - 1)
                        }
                    }
                },
                enabled = PagerState.currentPage > 0
            ) {
                Text("Previous")
            }
            Text(
                text = "Page ${PagerState.currentPage + 1} of $PageCount",
                style = MaterialTheme.typography.bodyMedium,
                color = TextColor
            )
            Button(
                onClick = {
                    CoroutineScope.launch {
                        if (PagerState.currentPage < PageCount - 1) {
                            PagerState.animateScrollToPage(PagerState.currentPage + 1)
                        }
                    }
                },
                enabled = PagerState.currentPage < PageCount - 1
            ) {
                Text("Next")
            }
        }
    }
}
@Composable
private fun EquationPage(pageIndex: Int) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Stage ${pageIndex + 1}",
                style = MaterialTheme.typography.titleLarge,
                color = TextColor
            )
            EquationBlock()
            EquationBlock()
            EquationBlock()
        }
    }
}