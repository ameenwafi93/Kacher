package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.Account
import com.example.ui.theme.DaftarThemeTokens

data class PaymentBrandMeta(
    val order: Int,
    val primaryUrl: String?,
    val fallbackUrl: String?,
    val brandColor: Color,
    val monogram: String,
    val contentScale: ContentScale = ContentScale.Crop,
    @DrawableRes val localDrawableRes: Int? = null,
)

fun paymentBrandFor(account: Account): PaymentBrandMeta? {
    val id = account.id.lowercase()
    val name = account.name.trim().lowercase()
    return when {
        id == "a_jawwalpay" || id == "a_jawwalpay_2" || name.contains("جوال") || name.contains("jawwal") -> PaymentBrandMeta(
            order = if (id == "a_jawwalpay_2") 4 else 0,
            primaryUrl = "https://play-lh.googleusercontent.com/T5ZKLHORu50r-8oFpBNNidaNk2Xk_EBD2xi1kOBID5DvbDACnHgWzYqPtTVyqs-YdtQdbRProzGzXYlIiqXHvMk=w240-h480-rw",
            fallbackUrl = "https://www.google.com/s2/favicons?sz=128&domain=jawwalpay.ps",
            brandColor = Color(0xFF5FA83E),
            monogram = "JP",
            contentScale = ContentScale.Crop,
        )
        id == "a_palpay" || id == "a_palpay_2" || name.contains("بالي بي") || name.contains("بال بي") || name.contains("palpay") || name.contains("محفظتي") -> PaymentBrandMeta(
            order = if (id == "a_palpay_2") 5 else 1,
            primaryUrl = null,
            fallbackUrl = null,
            brandColor = Color(0xFFD81B8C),
            monogram = "PP",
            contentScale = ContentScale.Crop,
            localDrawableRes = R.drawable.ic_palpay,
        )
        id == "a_bop" || id == "a_bop_2" || name.contains("بنك فلسطين") || name.contains("فلسطين") || name.contains("bop") || name.contains("palestine") -> PaymentBrandMeta(
            order = if (id == "a_bop_2") 6 else 2,
            primaryUrl = "https://images.seeklogo.com/logo-png/26/1/bank-of-palestine-logo-png_seeklogo-268232.png",
            fallbackUrl = "https://www.google.com/s2/favicons?sz=128&domain=bankofpalestine.com",
            brandColor = Color(0xFFB32572),
            monogram = "BOP",
            contentScale = ContentScale.Fit,
        )
        id == "a_cash" || id == "a_cash_2" || name == "نقدي" || name.contains("نقد") || name.contains("cash") || name.contains("صندوق") -> PaymentBrandMeta(
            order = if (id == "a_cash_2") 7 else 3,
            primaryUrl = null,
            fallbackUrl = null,
            brandColor = Color(0xFF0E7C66),
            monogram = "₪",
            contentScale = ContentScale.Fit,
            localDrawableRes = R.drawable.ic_cash,
        )
        else -> null
    }
}

fun defaultAccountSortOrder(account: Account): Int =
    paymentBrandFor(account)?.order ?: 8

@Composable
fun AccountIcon(
    account: Account,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val tokens = DaftarThemeTokens.colors
    val brand = remember(account.id, account.name) { paymentBrandFor(account) }
    val shape = RoundedCornerShape(10.dp)

    if (brand?.localDrawableRes != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(if (brand.contentScale == ContentScale.Fit) Color.White else Color.Transparent)
                .border(1.dp, tokens.line, shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = brand.localDrawableRes),
                contentDescription = account.name,
                contentScale = brand.contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (brand.contentScale == ContentScale.Fit) 3.dp else 0.dp),
            )
        }
    } else if (brand?.primaryUrl != null) {
        val urls = remember(brand.primaryUrl, brand.fallbackUrl) {
            listOfNotNull(brand.primaryUrl, brand.fallbackUrl)
        }
        var urlIndex by remember(brand.primaryUrl, brand.fallbackUrl) { mutableIntStateOf(0) }
        val activeUrl = urls.getOrNull(urlIndex)
        val context = LocalContext.current

        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, tokens.line, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (activeUrl != null) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(activeUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = account.name,
                    contentScale = brand.contentScale,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (brand.contentScale == ContentScale.Fit) 3.dp else 0.dp),
                    onError = {
                        if (urlIndex + 1 < urls.size) {
                            urlIndex += 1
                        } else {
                            urlIndex = urls.size
                        }
                    },
                    loading = {
                        BrandFallbackBox(brand = brand, size = size)
                    },
                    error = {
                        BrandFallbackBox(brand = brand, size = size)
                    },
                )
            } else {
                BrandFallbackBox(brand = brand, size = size)
            }
        }
    } else {
        val icon = when (account.type) {
            "bank" -> Icons.Outlined.AccountBalance
            "wallet" -> Icons.Outlined.AccountBalanceWallet
            else -> Icons.Outlined.Payments
        }
        val bg = brand?.brandColor?.copy(alpha = 0.14f) ?: tokens.brandSoft
        val fg = brand?.brandColor ?: MaterialTheme.colorScheme.primary
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = account.name,
                tint = fg,
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}

@Composable
private fun BrandFallbackBox(
    brand: PaymentBrandMeta,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brand.brandColor),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = brand.monogram,
            color = Color.White,
            fontSize = if (brand.monogram.length >= 3) (size.value * 0.28f).sp else (size.value * 0.36f).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
