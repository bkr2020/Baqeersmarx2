package com.example.ui.commerce

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.UserProfile
import com.example.data.commerce.KycIdType
import com.example.data.commerce.KycRecord
import com.example.data.commerce.KycStatus
import com.example.data.commerce.KycType
import com.example.data.commerce.ProductMediaHelper
import com.example.data.commerce.ShopLanguage
import com.example.data.commerce.VerifiedBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VaultCard
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGold
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueContainer
import com.example.ui.theme.VoidNavy
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import kotlinx.coroutines.launch

/**
 * Reusable Blue Verified Checkmark Badge for both verified Users and verified Companies/Shops.
 */
@Composable
fun VerifiedBlueBadge(
    isCompany: Boolean = false,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = if (isCompany) "Company KYC Verified" else "User KYC Verified",
        tint = VerifiedBlue,
        modifier = modifier.size(size)
    )
}

@Composable
fun CommerceKycScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    myKyc: KycRecord?,
    allKyc: List<KycRecord>,
    verifiedBadges: Map<String, VerifiedBadge>,
    language: ShopLanguage,
    onSubmitKyc: (
        kycType: KycType,
        fullName: String,
        idType: KycIdType,
        idNumber: String,
        companyName: String,
        rcNumber: String,
        tinNumber: String,
        businessAddress: String,
        documentImageUrl: String,
        cacDocImageUrl: String
    ) -> Unit,
    onReviewKyc: (KycRecord, Boolean, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isHausa = language == ShopLanguage.HAUSA
    val isMyBadgeActive = verifiedBadges.containsKey(profile.userId) || myKyc?.parsedStatus == KycStatus.APPROVED

    var adminFilter by remember { mutableStateOf(KycStatus.PENDING) }
    var showFormForUser by remember { mutableStateOf(myKyc == null || myKyc.parsedStatus == KycStatus.REJECTED) }

    var kycType by remember(myKyc?.id) { mutableStateOf(myKyc?.parsedType ?: KycType.USER) }
    var fullName by remember(myKyc?.id) { mutableStateOf(myKyc?.fullName?.ifBlank { profile.displayName } ?: profile.displayName) }
    var idType by remember(myKyc?.id) { mutableStateOf(myKyc?.parsedIdType ?: KycIdType.NIN) }
    var idNumber by remember(myKyc?.id) { mutableStateOf(myKyc?.idNumber.orEmpty()) }
    var companyName by remember(myKyc?.id) { mutableStateOf(myKyc?.companyName.orEmpty()) }
    var rcNumber by remember(myKyc?.id) { mutableStateOf(myKyc?.rcNumber.orEmpty()) }
    var tinNumber by remember(myKyc?.id) { mutableStateOf(myKyc?.tinNumber.orEmpty()) }
    var businessAddress by remember(myKyc?.id) { mutableStateOf(myKyc?.businessAddress.orEmpty()) }
    var docImage by remember(myKyc?.id) { mutableStateOf(myKyc?.documentImageUrl.orEmpty()) }
    var cacImage by remember(myKyc?.id) { mutableStateOf(myKyc?.cacDocImageUrl.orEmpty()) }
    var uploadingDoc by remember { mutableStateOf(false) }
    var uploadingCac by remember { mutableStateOf(false) }

    val idPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                uploadingDoc = true
                ProductMediaHelper.compressPhotoToDataUrl(context, uri)?.let { docImage = it }
                uploadingDoc = false
            }
        }
    }
    val cacPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                uploadingCac = true
                ProductMediaHelper.compressPhotoToDataUrl(context, uri)?.let { cacImage = it }
                uploadingCac = false
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = VerifiedBlue,
        unfocusedBorderColor = BorderNavy,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = VerifiedBlue,
        unfocusedLabelColor = TextSecondary
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(VoidNavy),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Blue Badge Hero Status Card
        item {
            Surface(
                color = when {
                    isMyBadgeActive -> VerifiedBlueContainer
                    myKyc?.parsedStatus == KycStatus.PENDING -> WarningContainer
                    myKyc?.parsedStatus == KycStatus.REJECTED -> ErrorContainer
                    else -> SurfaceNavy
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    when {
                        isMyBadgeActive -> VerifiedBlue.copy(alpha = 0.7f)
                        myKyc?.parsedStatus == KycStatus.PENDING -> WarningAmber.copy(alpha = 0.6f)
                        myKyc?.parsedStatus == KycStatus.REJECTED -> ErrorCrimson.copy(alpha = 0.6f)
                        else -> BorderNavy
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isMyBadgeActive) VerifiedBlue.copy(alpha = 0.18f) else ElevatedNavy),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isMyBadgeActive -> Icons.Filled.Verified
                                myKyc?.parsedStatus == KycStatus.PENDING -> Icons.Outlined.PendingActions
                                else -> Icons.Outlined.VerifiedUser
                            },
                            contentDescription = "KYC Status",
                            tint = when {
                                isMyBadgeActive -> VerifiedBlue
                                myKyc?.parsedStatus == KycStatus.PENDING -> WarningAmber
                                myKyc?.parsedStatus == KycStatus.REJECTED -> ErrorCrimson
                                else -> ChampagneGold
                            },
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when {
                                    isMyBadgeActive -> if (isHausa) "KYC Ya Tabbata!" else "KYC Verified!"
                                    myKyc?.parsedStatus == KycStatus.PENDING -> if (isHausa) "Yana Jiran Amincewa" else "Under Admin Review"
                                    myKyc?.parsedStatus == KycStatus.REJECTED -> if (isHausa) "An Ki Amincewa da KYC" else "KYC Rejected"
                                    else -> if (isHausa) "Sami Tambarin Bulu (KYC)" else "Get Verified Blue Badge"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (isMyBadgeActive) {
                                VerifiedBlueBadge(isCompany = myKyc?.parsedType == KycType.COMPANY, size = 18.dp)
                            }
                        }
                        Text(
                            text = when {
                                isMyBadgeActive -> if (myKyc?.parsedType == KycType.COMPANY) {
                                    "${myKyc.companyName.ifBlank { profile.displayName }} • Company Verified Blue Badge"
                                } else {
                                    "${profile.displayName} • Personal KYC Blue Badge active across Market & Chat"
                                }
                                myKyc?.parsedStatus == KycStatus.PENDING -> if (isHausa) {
                                    "Admin yana duba takardun ${myKyc.parsedType.labelHa}. Da zarar an amince za ka samu tambarin bulu."
                                } else {
                                    "Admin is reviewing your ${myKyc.parsedType.label}. Your blue checkmark activates upon approval."
                                }
                                myKyc?.parsedStatus == KycStatus.REJECTED -> myKyc.adminNote.ifBlank {
                                    if (isHausa) "Sake aika hoton takardun da suka bayyana sosai." else "Please update and resubmit clear documents."
                                }
                                else -> if (isHausa) {
                                    "Yi KYC na Mutum ko na Kamfani (CAC) don samun tambarin bulu na gaskiya a Kasuwa da Chat."
                                } else {
                                    "Verify as an Individual User or a Company (CAC) to earn the blue checkmark across SmartX Market & Chat."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Privacy Assurance
        item {
            Surface(
                color = SurfaceNavy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderNavy),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = VerifiedBlue, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isHausa) {
                            "Lambar ID da takardun CAC suna sirri tsakaninka da Admin kawai. Tambarin bulu kawai mutane za su gani."
                        } else {
                            "Your ID number & CAC documents stay strictly private to you and Admin. Only the blue badge is public."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Toggle to show/update KYC form when not pending or when rejected
        if (myKyc != null && myKyc.parsedStatus != KycStatus.PENDING && !showFormForUser && !isMyBadgeActive) {
            item {
                Button(
                    onClick = { showFormForUser = true },
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue, contentColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kyc_resubmit_toggle")
                ) {
                    Text(if (isHausa) "Sake Aika KYC" else "Resubmit KYC", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Submission Form for Users & Companies (also available to Admin if they want to verify their own company)
        if (!isMyBadgeActive && (myKyc == null || myKyc.parsedStatus == KycStatus.REJECTED || showFormForUser)) {
            item {
                VaultCard {
                    Text(
                        text = if (isHausa) "Zabi Nau'in KYC" else "Select Verification Type",
                        style = MaterialTheme.typography.titleSmall,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KycType.entries.forEach { option ->
                            val selected = kycType == option
                            FilterChip(
                                selected = selected,
                                onClick = { kycType = option },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (option == KycType.COMPANY) Icons.Outlined.Business else Icons.Outlined.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (isHausa) option.labelHa else option.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VerifiedBlueContainer,
                                    selectedLabelColor = VerifiedBlue,
                                    selectedLeadingIconColor = VerifiedBlue
                                ),
                                modifier = Modifier.weight(1f).testTag("kyc_type_${option.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    if (kycType == KycType.COMPANY) {
                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it.take(100) },
                            label = { Text(if (isHausa) "Sunan Kamfani / Shago *" else "Registered Company / Shop Name *") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("kyc_company_name")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = rcNumber,
                                onValueChange = { rcNumber = it.take(40) },
                                label = { Text("CAC RC / BN No. *") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f).testTag("kyc_rc_number")
                            )
                            OutlinedTextField(
                                value = tinNumber,
                                onValueChange = { tinNumber = it.take(40) },
                                label = { Text("TIN (Optional)") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f).testTag("kyc_tin_number")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = businessAddress,
                            onValueChange = { businessAddress = it.take(200) },
                            label = { Text(if (isHausa) "Adireshin Kamfani" else "Business Address") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("kyc_business_address")
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it.take(100) },
                        label = {
                            Text(
                                if (kycType == KycType.COMPANY)
                                    (if (isHausa) "Sunan Darakta / Mai Kamfani *" else "Director / Owner Full Name *")
                                else
                                    (if (isHausa) "Cikakken Suna *" else "Full Legal Name *")
                            )
                        },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("kyc_full_name")
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isHausa) "Nau'in Katin Shaida" else "ID Document Type",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(KycIdType.entries) { option ->
                            FilterChip(
                                selected = idType == option,
                                onClick = { idType = option },
                                label = { Text(option.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = ChampagneGold
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = idNumber,
                        onValueChange = { idNumber = it.take(40) },
                        label = { Text("${idType.label} Number *") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("kyc_id_number")
                    )
                    Spacer(Modifier.height(10.dp))

                    // Zero-Permission Photo Pickers for ID & CAC Certificate
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { idPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            border = BorderStroke(1.dp, if (docImage.isNotBlank()) VerifiedBlue else BorderNavy),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("kyc_pick_id_photo")
                        ) {
                            Icon(
                                if (docImage.isNotBlank()) Icons.Outlined.CheckCircle else Icons.Outlined.CloudUpload,
                                contentDescription = "Upload ID Photo",
                                tint = if (docImage.isNotBlank()) VerifiedBlue else TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    uploadingDoc -> "Loading..."
                                    docImage.isNotBlank() -> if (isHausa) "An sa ID" else "ID Added"
                                    else -> if (isHausa) "Hoton ID" else "ID Photo"
                                },
                                color = if (docImage.isNotBlank()) VerifiedBlue else TextPrimary,
                                maxLines = 1
                            )
                        }
                        if (kycType == KycType.COMPANY) {
                            OutlinedButton(
                                onClick = { cacPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                border = BorderStroke(1.dp, if (cacImage.isNotBlank()) VerifiedBlue else BorderNavy),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("kyc_pick_cac_photo")
                            ) {
                                Icon(
                                    if (cacImage.isNotBlank()) Icons.Outlined.CheckCircle else Icons.Outlined.Badge,
                                    contentDescription = "Upload CAC Certificate",
                                    tint = if (cacImage.isNotBlank()) VerifiedBlue else TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        uploadingCac -> "Loading..."
                                        cacImage.isNotBlank() -> if (isHausa) "An sa CAC" else "CAC Added"
                                        else -> if (isHausa) "Takardar CAC" else "CAC Doc"
                                    },
                                    color = if (cacImage.isNotBlank()) VerifiedBlue else TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (docImage.isNotBlank() || cacImage.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (docImage.isNotBlank()) {
                                AsyncImage(
                                    model = remember(docImage) { ProductMediaHelper.resolveImageModel(docImage) },
                                    contentDescription = "Selected ID document",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                            if (kycType == KycType.COMPANY && cacImage.isNotBlank()) {
                                AsyncImage(
                                    model = remember(cacImage) { ProductMediaHelper.resolveImageModel(cacImage) },
                                    contentDescription = "Selected CAC certificate",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSubmitKyc(
                                kycType, fullName, idType, idNumber,
                                companyName, rcNumber, tinNumber, businessAddress,
                                docImage, cacImage
                            )
                            showFormForUser = false
                        },
                        enabled = !uploadingDoc && !uploadingCac &&
                            fullName.trim().length >= 2 &&
                            idNumber.trim().length >= 4 &&
                            (kycType == KycType.USER || (companyName.trim().length >= 2 && rcNumber.trim().length >= 3)),
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue, contentColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("kyc_submit_button")
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isHausa) "Aika don Samun Tambarin Bulu" else "Submit for Blue Badge Verification",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Admin Review Queue (Both Users & Companies)
        if (isAdmin) {
            item {
                Text(
                    text = if (isHausa) "Admin: Tantance Masu Amfani da Kamfanoni" else "Admin KYC Review Queue",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KycStatus.entries.forEach { st ->
                        val count = allKyc.count { it.parsedStatus == st }
                        FilterChip(
                            selected = adminFilter == st,
                            onClick = { adminFilter = st },
                            label = { Text("${st.label} ($count)", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VerifiedBlueContainer,
                                selectedLabelColor = VerifiedBlue
                            ),
                            modifier = Modifier.testTag("kyc_admin_filter_${st.name.lowercase()}")
                        )
                    }
                }
            }
            val queue = allKyc.filter { it.parsedStatus == adminFilter }
            if (queue.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No ${adminFilter.label} KYC Requests",
                        subtitle = "User and Company verification submissions will appear here for review.",
                        icon = Icons.Outlined.VerifiedUser
                    )
                }
            } else {
                items(queue, key = { it.userId.ifBlank { it.id } }) { rec ->
                    AdminKycReviewCard(record = rec, onReview = onReviewKyc)
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun AdminKycReviewCard(
    record: KycRecord,
    onReview: (KycRecord, Boolean, String) -> Unit
) {
    var note by remember(record.id, record.adminNote) { mutableStateOf(record.adminNote) }
    val isCompany = record.parsedType == KycType.COMPANY

    VaultCard(highlightGold = record.parsedStatus == KycStatus.PENDING) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isCompany && record.companyName.isNotBlank()) record.companyName else record.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.parsedStatus == KycStatus.APPROVED) {
                    VerifiedBlueBadge(isCompany = isCompany, size = 16.dp)
                }
            }
            Surface(
                color = if (isCompany) GoldContainer else VerifiedBlueContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isCompany) "COMPANY" else "USER",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCompany) ChampagneGold else VerifiedBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Applicant: ${record.fullName} (${record.userEmail})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text("${record.parsedIdType.label}: ${record.idNumber}", style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
        if (isCompany) {
            Text("CAC RC/BN: ${record.rcNumber}${if (record.tinNumber.isNotBlank()) " • TIN: ${record.tinNumber}" else ""}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            if (record.businessAddress.isNotBlank()) {
                Text("Address: ${record.businessAddress}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        if (record.documentImageUrl.isNotBlank() || record.cacDocImageUrl.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (record.documentImageUrl.isNotBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AsyncImage(
                            model = remember(record.documentImageUrl) { ProductMediaHelper.resolveImageModel(record.documentImageUrl) },
                            contentDescription = "ID Document",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Text("ID Doc", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                if (record.cacDocImageUrl.isNotBlank()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AsyncImage(
                            model = remember(record.cacDocImageUrl) { ProductMediaHelper.resolveImageModel(record.cacDocImageUrl) },
                            contentDescription = "CAC Certificate",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Text("CAC Doc", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(300) },
            label = { Text("Admin note / rejection reason") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RoyalGold,
                unfocusedBorderColor = BorderNavy,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            if (record.parsedStatus != KycStatus.APPROVED) {
                Button(
                    onClick = { onReview(record, true, note) },
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue, contentColor = TextPrimary),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("kyc_approve_${record.userId}")
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approve & Blue Tick", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = { onReview(record, false, note.ifBlank { "Documents rejected. Please re-upload clear photos." }) },
                border = BorderStroke(1.dp, ErrorCrimson),
                modifier = Modifier.weight(1f).height(48.dp).testTag("kyc_reject_${record.userId}")
            ) {
                Icon(Icons.Outlined.Close, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (record.parsedStatus == KycStatus.APPROVED) "Revoke" else "Reject", color = ErrorCrimson)
            }
        }
    }
}
