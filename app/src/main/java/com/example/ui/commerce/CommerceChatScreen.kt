package com.example.ui.commerce

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UserProfile
import com.example.data.commerce.ShopChatMessage
import com.example.data.commerce.ShopChatThread
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.ShopSeller
import com.example.data.commerce.VerifiedBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VaultCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import kotlinx.coroutines.flow.Flow

@Composable
fun CommerceChatScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    threads: List<ShopChatThread>,
    activeThread: ShopChatThread?,
    observeMessages: (String) -> Flow<List<ShopChatMessage>>,
    onSelectThread: (ShopChatThread?) -> Unit,
    onStartGeneralChat: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    approvedSellers: List<ShopSeller> = emptyList(),
    verifiedBadges: Map<String, VerifiedBadge> = emptyMap(),
    onStartShopChat: (ShopSeller) -> Unit = {},
    language: ShopLanguage = ShopLanguage.ENGLISH
) {
    val isHausa = language == ShopLanguage.HAUSA
    val chatableShops = remember(approvedSellers, profile.userId) {
        approvedSellers.filter { it.ownerUid != profile.userId && it.id != profile.userId }
    }

    if (activeThread == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(VoidNavy),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isAdmin) {
                item {
                    VaultCard(
                        highlightGold = true,
                        onClick = onStartGeneralChat,
                        modifier = Modifier.testTag("start_general_seller_chat")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Storefront, contentDescription = null, tint = ChampagneGold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (isHausa) "Yi magana da Baqeer SmartX" else "Message Baqeer SmartX",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneGold
                                    )
                                    VerifiedBlueBadge(isCompany = true, size = 16.dp)
                                }
                                Text(
                                    text = if (isHausa) "Tambayi game da oda, kaya, isarwa ko farashi" else "Ask about orders, stock, delivery or pricing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (chatableShops.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isHausa) "Shagunan da za ka iya magana da su" else "Message a Verified Shop",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(chatableShops, key = { it.id }) { shop ->
                                Surface(
                                    color = SurfaceNavy,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderNavy),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onStartShopChat(shop) }
                                        .testTag("chat_shop_${shop.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(GoldContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = shop.businessName.take(1).uppercase().ifBlank { "S" },
                                                color = ChampagneGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = shop.businessName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (verifiedBadges.containsKey(shop.ownerUid) || verifiedBadges.containsKey(shop.id)) {
                                                    VerifiedBlueBadge(
                                                        isCompany = (verifiedBadges[shop.ownerUid] ?: verifiedBadges[shop.id])?.isCompany == true,
                                                        size = 14.dp
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (isHausa) "Danna don magana" else "Tap to chat",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (threads.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (isHausa) "Babu Tattaunawa Tukunna" else "No Conversations Yet",
                        subtitle = if (isAdmin)
                            "Customer inquiries from product pages will appear here."
                        else if (isHausa)
                            "Danna kowane shago a sama ko ka danna Chat Seller a kan kaya don fara magana."
                        else
                            "Tap any shop above or Chat Seller on any product to start messaging.",
                        icon = Icons.Outlined.ChatBubbleOutline
                    )
                }
            } else {
                items(threads.sortedByDescending { it.updatedAt?.seconds ?: 0L }, key = { it.id }) { thread ->
                    val peerName = if (isAdmin || thread.sellerUid == profile.userId) thread.buyerName else thread.sellerName
                    VaultCard(
                        onClick = { onSelectThread(thread) },
                        modifier = Modifier.testTag("chat_thread_${thread.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = peerName.take(1).uppercase().ifBlank { "S" },
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val peerUid = if (isAdmin || thread.sellerUid == profile.userId) thread.buyerUid else thread.sellerUid
                                    val peerBadge = verifiedBadges[peerUid]
                                    val isPeerVerified = peerUid == "BAQEER" || peerBadge != null
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = peerName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isPeerVerified) {
                                            VerifiedBlueBadge(
                                                isCompany = peerUid == "BAQEER" || peerBadge?.isCompany == true,
                                                size = 14.dp
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatTimestamp(thread.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = thread.productName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = thread.lastMessage.ifBlank { "Tap to send first message" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    } else {
        val messagesFlow = remember(activeThread.id) { observeMessages(activeThread.id) }
        val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        val listState = rememberLazyListState()
        var draft by remember { mutableStateOf("") }

        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidNavy)
                .imePadding()
        ) {
            // Thread Header
            Surface(
                color = SurfaceNavy,
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectThread(null) }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "All chats", tint = ChampagneGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val headerPeerUid = if (isAdmin || activeThread.sellerUid == profile.userId) activeThread.buyerUid else activeThread.sellerUid
                        val headerBadge = verifiedBadges[headerPeerUid]
                        val headerVerified = headerPeerUid == "BAQEER" || headerBadge != null
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (isAdmin || activeThread.sellerUid == profile.userId) activeThread.buyerName else activeThread.sellerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (headerVerified) {
                                VerifiedBlueBadge(
                                    isCompany = headerPeerUid == "BAQEER" || headerBadge?.isCompany == true,
                                    size = 16.dp
                                )
                            }
                        }
                        Text(
                            text = "Re: ${activeThread.productName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = "Start the conversation about ${activeThread.productName}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == profile.userId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isMine) GoldContainer else SurfaceNavy,
                            shape = RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = if (isMine) 14.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 14.dp
                            ),
                            border = BorderStroke(1.dp, if (isMine) RoyalGold.copy(alpha = 0.5f) else BorderNavy),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                if (!isMine) {
                                    val senderBadge = verifiedBadges[msg.senderUid]
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold
                                        )
                                        if (senderBadge != null) {
                                            VerifiedBlueBadge(isCompany = senderBadge.isCompany, size = 12.dp)
                                        }
                                    }
                                }
                                Text(text = msg.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = formatTimestamp(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Surface(color = SurfaceNavy, border = BorderStroke(1.dp, BorderNavy), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(800) },
                        placeholder = { Text("Write a message...", color = TextSecondary) },
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (draft.isNotBlank()) {
                                onSendMessage(activeThread.id, draft)
                                draft = ""
                            }
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalGold,
                            unfocusedBorderColor = BorderNavy,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = RoyalGold
                        ),
                        modifier = Modifier.weight(1f).testTag("chat_message_input")
                    )
                    FilledIconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendMessage(activeThread.id, draft)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = RoyalGold,
                            contentColor = OnGold,
                            disabledContainerColor = ElevatedNavy,
                            disabledContentColor = TextSecondary
                        ),
                        modifier = Modifier.size(48.dp).testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send message")
                    }
                }
            }
        }
    }
}
