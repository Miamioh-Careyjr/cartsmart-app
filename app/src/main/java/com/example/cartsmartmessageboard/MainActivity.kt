package com.example.cartsmartmessageboard

// CartSmart: login, home, message board, and the Firestore price screens (Prices + My list) in one file.
// Prices come from Firestore (products, stores, stores/{storeID}/items), written by the cloud price job.
// The app only reads them, so there are no API keys in the app.

import android.os.Bundle
import android.widget.Toast
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.text.input.ImeAction
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import android.content.Context
import android.graphics.BitmapFactory
import android.text.format.DateUtils
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import kotlin.math.abs
import kotlin.math.min

// ---- Palette ------------------------------------------------------------
private val CartGreen = Color(0xFF2E7D5B)
private val CartDarkGreen = Color(0xFF16634D)
private val CartDialogGreen = Color(0xFF2E6B4F)
private val CartBackground = Color(0xFFF5FAF7)
private val CartBorder = Color(0xFF73AFC1)
private val CartGray = Color(0xFF777777)
private val ButtonGrey = Color(0xFF7A7A7A)
private val FieldOutline = Color(0xFF111111)
private val ScreenBg = Color(0xFFF4F8F5)


// ---- Navigation ---------------------------------------------------------
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object PriceComparison : Screen("price_comparison")
    data object Chat : Screen("chat")
    data object Stores : Screen("stores")
    data object Spending : Screen("spending")
    data object Logout : Screen("logout")
}


// ---- Model --------------------------------------------------------------
data class InfoSection(
    val title: String,
    val description: String,
    val button: String?,
    @DrawableRes val image: Int,
    val imageFirst: Boolean,
    val route: String? = null
)

data class Post(
    val id: String,
    val username: String,
    val text: String
)

// ---- Activity -----------------------------------------------------------
class MainActivity : ComponentActivity() {
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()


        setContent {
            CartSmartApp(auth = auth, db = db)
        }
    }
}

@Composable
fun CartSmartApp(auth: FirebaseAuth, db: FirebaseFirestore) {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = ScreenBg) {
            var currentUser by remember { mutableStateOf(auth.currentUser) }

            if (currentUser != null) {
                HomeScreen(
                    user = currentUser!!,
                    db = db,
                    onLogout = {
                        auth.signOut()
                        currentUser = null
                    }

                )
            } else {
                AuthScreen(
                    auth = auth,
                    db = db,
                    onAuthSuccess = { user -> currentUser = user }
                )
            }
        }
    }
}


// ---- Validation ---------------------------------------------------------
fun validatePassword(password: String): String? {
    if (password.length < 8) return "Password must be at least 8 characters long."
    if (!password.any { it.isUpperCase() }) return "Password must contain at least one uppercase letter."
    if (!password.any { it.isLowerCase() }) return "Password must contain at least one lowercase letter."
    if (!password.any { !it.isLetterOrDigit() && !it.isWhitespace() })
        return "Password must contain at least one special character (e.g., !@#$%^&*)."
    return null
}


fun validateUsername(username: String): String? {
    if (username.isBlank()) return "Please choose a username."
    if (username.length < 3) return "Username must be at least 3 characters."
    if (username.contains(" ")) return "Username cannot contain spaces."
    return null
}


// ---- Auth UI ------------------------------------------------------------
@Composable
fun FieldLabel(text: String, color: Color = CartGreen) {
    Text(
        text = text,
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}


@Composable
fun CartTextField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        shape = RoundedCornerShape(50),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FieldOutline,
            unfocusedBorderColor = FieldOutline,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            cursorColor = CartGreen
        ),
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .height(56.dp)
    )
}


@Composable
fun CartButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ButtonGrey,
            contentColor = Color.White,
            disabledContainerColor = ButtonGrey.copy(alpha = 0.5f),
            disabledContentColor = Color.White.copy(alpha = 0.8f)
        ),
        modifier = Modifier
            .fillMaxWidth(0.75f)
            .height(52.dp)
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}


@Composable
fun AuthScreen(
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    onAuthSuccess: (FirebaseUser?) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isLoginMode by remember { mutableStateOf(true) }
    var showAccountCreatedDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current


    val isPasswordValid = validatePassword(password) == null
    val isUsernameValid = validateUsername(username) == null


    val isFormValid = email.isNotBlank() &&
            isPasswordValid &&
            (isLoginMode || isUsernameValid)


    if (showAccountCreatedDialog) {
        AlertDialog(
            onDismissRequest = { showAccountCreatedDialog = false },
            containerColor = ScreenBg,
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Congratulations!",
                        color = CartDialogGreen,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "You have created an account.",
                        color = CartDialogGreen,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showAccountCreatedDialog = false },
                        shape = RoundedCornerShape(2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CartDialogGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth(0.6f)
                    ) {
                        Text("OK", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {}
        )
    }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBg)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isLoginMode) "CartSmart" else "Sign Up",
            color = CartGreen,
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )


        if (isLoginMode) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Grocery price Comparison App",
                color = CartGreen,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }


        Spacer(modifier = Modifier.height(48.dp))


        // ---- EMAIL ----
        FieldLabel("EMAIL", color = if (isLoginMode) FieldOutline else CartGreen)
        Spacer(modifier = Modifier.height(6.dp))
        CartTextField(
            value = email,
            onValueChange = { email = it },
            keyboardType = KeyboardType.Email
        )


        // ---- USERNAME (sign-up only) ----
        if (!isLoginMode) {
            Spacer(modifier = Modifier.height(22.dp))
            FieldLabel("USERNAME")
            Spacer(modifier = Modifier.height(6.dp))
            CartTextField(value = username, onValueChange = { username = it })
        }


        // ---- PASSWORD ----
        Spacer(modifier = Modifier.height(22.dp))
        FieldLabel("PASSWORD", color = if (isLoginMode) FieldOutline else CartGreen)
        Spacer(modifier = Modifier.height(6.dp))
        CartTextField(
            value = password,
            onValueChange = {
                password = it
                passwordError = null
            },
            isPassword = true
        )


        if (passwordError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = passwordError!!,
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (password.isNotEmpty() && !isPasswordValid) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = validatePassword(password) ?: "",
                color = CartGreen,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.85f)
            )
        }


        Spacer(modifier = Modifier.height(36.dp))


        CartButton(
            text = when {
                isLoading -> "Please wait..."
                isLoginMode -> "Login"
                else -> "Create Account"
            },
            enabled = !isLoading && isFormValid,
            onClick = {
                val cleanEmail = email.trim()
                if (cleanEmail.isBlank()) {
                    Toast.makeText(context, "Please enter an email address.", Toast.LENGTH_SHORT).show()
                    return@CartButton
                }


                if (isLoginMode) {
                    val validationError = validatePassword(password)
                    if (validationError != null) {
                        passwordError = validationError
                        Toast.makeText(context, validationError, Toast.LENGTH_SHORT).show()
                        return@CartButton
                    }
                    isLoading = true
                    auth.signInWithEmailAndPassword(cleanEmail, password)
                        .addOnCompleteListener { task ->
                            isLoading = false
                            if (task.isSuccessful) {
                                val uid = auth.currentUser?.uid
                                if (uid != null) {
                                    db.collection("users").document(uid)
                                        .update("lastLogin", System.currentTimeMillis())
                                }
                                Toast.makeText(context, "Login successful!", Toast.LENGTH_SHORT).show()
                                onAuthSuccess(auth.currentUser)
                            } else {
                                Toast.makeText(context, "Login Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                } else {
                    val usernameError = validateUsername(username)
                    if (usernameError != null) {
                        Toast.makeText(context, usernameError, Toast.LENGTH_SHORT).show()
                        return@CartButton
                    }
                    val validationError = validatePassword(password)
                    if (validationError != null) {
                        passwordError = validationError
                        Toast.makeText(context, validationError, Toast.LENGTH_SHORT).show()
                        return@CartButton
                    }
                    isLoading = true
                    auth.createUserWithEmailAndPassword(cleanEmail, password)
                        .addOnCompleteListener { task ->
                            isLoading = false
                            if (task.isSuccessful) {
                                val user = auth.currentUser
                                if (user != null) {
                                    val userData = hashMapOf(
                                        "uid" to user.uid,
                                        "email" to cleanEmail,
                                        "username" to username.trim(),
                                        "createdAt" to System.currentTimeMillis(),
                                        "lastLogin" to System.currentTimeMillis()
                                    )
                                    db.collection("users").document(user.uid)
                                        .set(userData)
                                        .addOnFailureListener { e ->
                                            Toast.makeText(context, "Firestore Note: ${e.message}", Toast.LENGTH_LONG).show()
                                        }
                                }
                                auth.signOut()
                                email = ""
                                username = ""
                                password = ""
                                showAccountCreatedDialog = true
                            } else {
                                Toast.makeText(context, "Sign Up Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                }
            }
        )


        Spacer(modifier = Modifier.height(18.dp))


        if (isLoginMode) {
            CartButton(
                text = "Sign up",
                enabled = !isLoading,
                onClick = {
                    isLoginMode = false
                    email = ""
                    username = ""
                    password = ""
                    passwordError = null
                }
            )
        } else {
            TextButton(
                onClick = {
                    isLoginMode = true
                    email = ""
                    username = ""
                    password = ""
                    passwordError = null
                }
            ) {
                Text(
                    "Already have an account? Log In",
                    color = CartGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}


// ---- Logged-in container: hosts the nav graph ----------------------------
@Composable
fun HomeScreen(
    user: FirebaseUser,
    db: FirebaseFirestore,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()


    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    CartSmartTopBar(
                        user = user,
                        db = db,
                        onLogoutClick = { navController.navigate(Screen.Logout.route) }
                    )
                }
            ) { innerPadding ->
                CartSmartScreen(
                    modifier = Modifier.padding(innerPadding),
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
        }
        composable(Screen.PriceComparison.route) {
            PricesScreen(onExit = { navController.popBackStack() })
        }
        composable(Screen.Chat.route) {
            MessageBoardScreen(user = user, navController = navController)
        }
        composable(Screen.Stores.route) {
            PlaceholderPage("Stores available", navController)
        }
        composable(Screen.Spending.route) {
            PlaceholderPage("Spending tracker", navController)
        }
        composable(Screen.Logout.route) {
            LogoutPage(
                navController = navController,
                onConfirmLogout = onLogout
            )
        }
    }
}


// ---- Top bar with logout -------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartSmartTopBar(
    user: FirebaseUser,
    db: FirebaseFirestore,
    onLogoutClick: () -> Unit
) {
    var firestoreUsername by remember { mutableStateOf("") }


    LaunchedEffect(user.uid) {
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    firestoreUsername = document.getString("username") ?: ""
                }
            }
    }


    TopAppBar(
        title = {
            Column {
                Text(
                    text = "CartSmart",
                    color = CartGreen,
                    fontWeight = FontWeight.Bold
                )
                if (firestoreUsername.isNotBlank()) {
                    Text(
                        text = "Hi, $firestoreUsername",
                        color = CartDarkGreen,
                        fontSize = 12.sp
                    )
                }
            }
        },
        actions = {
            TextButton(onClick = onLogoutClick) {
                Text(
                    text = "Logout",
                    color = CartGray,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = CartBackground
        )
    )
}


// ---- Home screen content -------------------------------------------------
@Composable
fun CartSmartScreen(
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit = {}
) {
    val sections = listOf(
        InfoSection(
            title = "Simplifying the grocery store experience",
            description = "Compare a vast amount of grocery prices and find the most affordable ones, " +
                    "and start the day great by making shopping decisions that make a difference.",
            button = "Price comparison",
            image = R.drawable.pricecomparison,
            imageFirst = true,
            route = Screen.PriceComparison.route
        ),
        InfoSection(
            title = "Connect and share with others",
            description = "Chat with other shoppers, exchange experiences and share recommendations, " +
                    "and discover all new information to use with your grocery shopping.",
            button = "Chat",
            image = R.drawable.shopperchat,
            imageFirst = false,
            route = Screen.Chat.route
        ),
        InfoSection(
            title = "Discover a vast selection of stores available",
            description = "Browse the vast selection of stores that are available in CartSmart for your shopping journey. " +
                    "See what products are available and where before starting your shopping trip.",
            button = "Stores available",
            image = R.drawable.storeaisle,
            imageFirst = true,
            route = Screen.Stores.route
        ),
        InfoSection(
            title = "Keep track of how much you spend with CartSmart",
            description = "Monitor your purchases and understand how much you spend on grocery " +
                    "shopping today.",
            button = "Spending tracker",
            image = R.drawable.piggybank,
            imageFirst = false,
            route = Screen.Spending.route
        ),
        InfoSection(
            title = "Thank you so much for using CartSmart",
            description = "CartSmart intends to further refine the way that normal grocery shopping is done. " +
                    "Join together in a community that strives for better grocery shopping experiences.",
            button = null,
            image = R.drawable.community,
            imageFirst = true
        )
    )


    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CartBackground),
        contentPadding = PaddingValues(bottom = 40.dp)
    ) {
        item { HeroSection(onNavigate) }
        item { SectionHeading("PRICE COMPARISONS") }
        items(sections) { section -> InfoRow(section, onNavigate) }
        item { SectionHeading("CARTSMART FEATURES") }
        item { FeatureSection(onNavigate) }
        item { SavingSection(onNavigate) }
        item { FooterSection() }
    }
}


@Composable
private fun HeroSection(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.padding(20.dp)) {
        Text(
            text = "CartSmart Grocery Savings",
            color = CartGreen,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )


        Spacer(Modifier.height(20.dp))


        Image(
            painter = painterResource(R.drawable.groceryhero),
            contentDescription = "Grocery cart",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(14.dp))
        )


        Spacer(Modifier.height(24.dp))


        Text(
            text = "CartSmart:\ngrocery savings",
            color = CartGreen,
            fontSize = 31.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.ExtraBold
        )


        Spacer(Modifier.height(10.dp))


        Text(
            text = "This app is designed to help shoppers save money " +
                    "on grocery shopping and helps them achieve low prices.",
            color = CartDarkGreen,
            fontSize = 14.sp
        )


        Spacer(Modifier.height(18.dp))


        Button(
            onClick = { onNavigate(Screen.PriceComparison.route) },
            colors = ButtonDefaults.buttonColors(containerColor = CartGray),
            shape = RoundedCornerShape(2.dp)
        ) {
            Text("Start searching")
        }


        Spacer(Modifier.height(8.dp))


        TextButton(
            onClick = { onNavigate(Screen.Chat.route) },
            modifier = Modifier.align(Alignment.Start),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
        ) {
            Text(
                text = "START CHATTING →",
                color = CartGreen,
                fontWeight = FontWeight.Bold
            )
        }


        Spacer(Modifier.height(8.dp))


        TextButton(
            onClick = { onNavigate(Screen.Stores.route) },
            modifier = Modifier.align(Alignment.Start),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
        ) {
            Text(
                text = "STORES AVAILABLE →",
                color = CartGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        color = CartGreen,
        fontSize = 25.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(
            start = 20.dp,
            end = 20.dp,
            top = 30.dp,
            bottom = 16.dp
        )
    )
}


@Composable
private fun InfoRow(section: InfoSection, onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (section.imageFirst) {
            SectionImage(section)
            Spacer(Modifier.height(12.dp))
            SectionCard(section, onNavigate)
        } else {
            SectionCard(section, onNavigate)
            Spacer(Modifier.height(12.dp))
            SectionImage(section)
        }
    }
}


@Composable
private fun SectionImage(section: InfoSection) {
    Image(
        painter = painterResource(section.image),
        contentDescription = section.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}


@Composable
private fun SectionCard(section: InfoSection, onNavigate: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CartBackground),
        border = BorderStroke(width = 1.dp, color = CartBorder)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = section.title,
                color = CartGreen,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )


            Spacer(Modifier.height(10.dp))


            Text(
                text = section.description,
                color = CartDarkGreen,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )


            val label = section.button
            val route = section.route
            if (label != null && route != null) {
                Spacer(Modifier.height(18.dp))


                Button(
                    onClick = { onNavigate(route) },
                    colors = ButtonDefaults.buttonColors(containerColor = CartGray),
                    shape = RoundedCornerShape(2.dp)
                ) {
                    Text(label)
                }
            }
        }
    }
}


@Composable
private fun FeatureSection(onNavigate: (String) -> Unit) {
    val features = listOf(
        Triple(
            "Price Comparison",
            "Compare prices across different stores/locations to find the best deals and save money on everyday essentials.",
            Screen.PriceComparison.route
        ),
        Triple(
            "Connect with Others",
            "Our chatting feature allows other shopping enthusiasts to interact with one another for information.",
            Screen.Chat.route
        ),
        Triple(
            "Store Selection",
            "Our store selection feature allows to view the stores we have available in our database for a look into the prices of nearby stores.",
            Screen.Stores.route
        )
    )


    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        features.forEach { (title, description, route) ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = CartGreen),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )


                    Spacer(Modifier.height(28.dp))


                    Text(
                        text = description,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp
                    )


                    Spacer(Modifier.height(18.dp))


                    FilledIconButton(
                        onClick = { onNavigate(route) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.25f)
                        )
                    ) {
                        Text("→", color = Color.White)
                    }
                }
            }
        }
    }
}


@Composable
private fun SavingSection(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.padding(top = 30.dp)) {
        Image(
            painter = painterResource(R.drawable.freshfood),
            contentDescription = "Fresh groceries",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        )


        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Start Saving Today!",
                color = CartGreen,
                fontSize = 30.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )


            Spacer(Modifier.height(20.dp))


            ActionButton("Start chatting", "Interact with others", Screen.Chat.route, onNavigate)
            ActionButton("Stores available", "See what is available", Screen.Stores.route, onNavigate)
            ActionButton("Start comparing prices", "Compare now", Screen.PriceComparison.route, onNavigate)
        }


        Text(
            text = "CartSmart's\nVarious Features",
            color = CartGreen,
            fontSize = 28.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 20.dp)
        )


        Text(
            text = "Discuss with other shoppers, compare grocery prices, and find nearby stores " +
                    "that make grocery shopping that much easier.",
            color = CartDarkGreen,
            modifier = Modifier.padding(20.dp)
        )


        Image(
            painter = painterResource(R.drawable.phonemockup),
            contentDescription = "CartSmart app preview",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        )
    }
}


@Composable
private fun ActionButton(
    title: String,
    subtitle: String,
    route: String,
    onNavigate: (String) -> Unit
) {
    Button(
        onClick = { onNavigate(route) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CartGreen),
        shape = RoundedCornerShape(7.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(text = title, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}


@Composable
private fun FooterSection() {
    Column(modifier = Modifier.padding(20.dp)) {
        Text(
            text = "CartSmart App",
            color = CartGreen,
            fontWeight = FontWeight.Bold
        )


        Spacer(Modifier.height(14.dp))


        Text(
            text = "Achieve affordable and\nsatisfying prices today!",
            color = CartGreen,
            fontSize = 27.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )


        Spacer(Modifier.height(70.dp))


        Text(
            text = "GET IN TOUCH NOW!",
            color = CartGreen,
            fontWeight = FontWeight.Bold
        )


        Spacer(Modifier.height(8.dp))


        Text(
            text = "Phone: 513-858-9655 \nEmail: contact@cartsmart.app\nSocial Media: @CartSmartApp",
            color = CartDarkGreen,
            fontSize = 12.sp
        )
    }
}


// ---- Logout page with confirmation ---------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogoutPage(
    navController: NavHostController,
    onConfirmLogout: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Logout") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("←", fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CartBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CartBackground)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Logout of CartSmart?",
                color = CartGreen,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "You will need to sign in again to compare prices, chat with shoppers and browse stores.",
                color = CartDarkGreen,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { navController.popBackStack() },
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text("Cancel", color = CartGreen)
                }


                Spacer(Modifier.width(12.dp))


                Button(
                    onClick = { showDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CartGray),
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text("Logout")

                }
            }
        }
    }


    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Confirm logout") },
            text = { Text("Are you sure you want to log out and close this session?") },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onConfirmLogout()
                }) {
                    Text("Yes, logout", color = CartGray, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Stay signed in", color = CartGreen)
                }
            }
        )
    }
}

// ---- Message board destination -----------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageBoardScreen(
    user: FirebaseUser,
    navController: NavHostController
) {
    val db = remember { Firebase.firestore }
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Connecting...") }
    var myUsername by remember { mutableStateOf("") }
    val posts = remember { mutableStateListOf<Post>() }
    val listState = rememberLazyListState()


    // Posts live in Firestore at rooms/general/posts.
    val postsRef = remember {
        db.collection("rooms").document("general").collection("posts")
    }


    // Pull the signed-in user's username once, same field the top bar reads.
    LaunchedEffect(user.uid) {
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    myUsername = document.getString("username") ?: ""
                }
            }
    }


    DisposableEffect(Unit) {
        val listener = postsRef
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    status = "Error: ${error.message}"
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    posts.clear()
                    snapshot.documents.forEach { doc ->
                        posts.add(
                            Post(
                                id = doc.id,
                                username = doc.getString("username") ?: "USERNAME",
                                text = doc.getString("text") ?: ""
                            )
                        )
                    }
                    status = if (snapshot.metadata.isFromCache) "Offline (cached)" else "Live"
                }
            }
        onDispose { listener.remove() }
    }


    LaunchedEffect(posts.size) {
        if (posts.isNotEmpty()) listState.animateScrollToItem(0)
    }


    Scaffold(
        containerColor = CartBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "CartSmart Message Board",
                        color = CartGreen,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("←", fontSize = 30.sp, color = Color.Black)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CartBackground
                )
            )
        },
        bottomBar = {
            Surface(color = CartBackground) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FieldOutline,
                            unfocusedBorderColor = FieldOutline,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            cursorColor = CartGreen
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val clean = text.trim()
                            if (clean.isNotEmpty()) {
                                postsRef.add(
                                    hashMapOf(
                                        "text" to clean,
                                        // Username straight from the signed-in user's doc
                                        "username" to myUsername.ifBlank { "USERNAME" },
                                        "uid" to user.uid,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                text = ""
                            }
                        },
                        enabled = myUsername.isNotBlank() && text.isNotBlank(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ButtonGrey,
                            contentColor = Color.White,
                            disabledContainerColor = ButtonGrey.copy(alpha = 0.5f),
                            disabledContentColor = Color.White.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Send", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CartBackground),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            if (posts.isEmpty() && status.startsWith("Error")) {
                item {
                    Text(
                        text = status,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                }
            }
            items(posts) { post ->
                MessageBubble(post)
            }
        }
    }
}


@Composable
private fun MessageBubble(post: Post) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = post.username,
            color = CartGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            color = Color(0xFFD9DDE6),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Text(
                text = post.text,
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}


// ---- Placeholder destination pages ---------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderPage(title: String, navController: NavHostController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("←", fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CartBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CartBackground),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                color = CartGreen,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "This page is ready for your content.",
                color = CartDarkGreen,
                fontSize = 14.sp
            )
        }
    }
}

// =====================================================================
// Price screens: two tabs (Prices, My list), opened from the home screen
// =====================================================================

@Composable
fun PricesScreen(onExit: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val repo = remember { PriceRepository() }
    val shopping = remember { ShoppingList(context) }

    val products by remember { repo.products() }.collectAsState(initial = Loaded(emptyList(), loading = true))
    val stores by remember { repo.stores() }.collectAsState(initial = emptyMap())
    val list by shopping.items.collectAsState()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    // Back closes an open item first; otherwise the NavHost takes it back to the home screen.
    BackHandler(enabled = openId != null) { openId = null }

    Scaffold(
        // Each price screen's TopAppBar handles the status bar, so the Scaffold only pads for the bottom bar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0; openId = null },
                    icon = { Icon(Icons.prices, contentDescription = null) },
                    label = { Text("Prices") },
                    modifier = Modifier.testTag("tab_prices"),
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1; openId = null },
                    icon = { Icon(Icons.cart, contentDescription = null) },
                    label = { Text(if (list.isEmpty()) "My list" else "My list (${list.values.sum()})") },
                    modifier = Modifier.testTag("tab_list"),
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            val open = openId?.let { id -> products.data.firstOrNull { it.id == id } }
            when {
                open != null -> {
                    val listings = remember(open.id) { repo.listings(open) }
                    ProductDetailScreen(
                        product = open,
                        stores = stores,
                        quantity = list[open.id] ?: 0,
                        listingsFlow = listings,
                        onQuantity = { shopping.set(open.id, it) },
                        onBack = { openId = null },
                    )
                }
                tab == 0 -> ProductListScreen(
                    state = products,
                    query = query,
                    onQuery = { query = it },
                    list = list,
                    onOpen = { openId = it },
                    onQuantity = shopping::set,
                    onExit = onExit,
                )
                else -> ShoppingListScreen(
                    products = products.data,
                    list = list,
                    onQuantity = shopping::set,
                    onOpen = { openId = it },
                    onExit = onExit,
                )
            }
        }
    }
}

// =====================================================================
// Data: what the price job writes to Firestore
// =====================================================================

// Store IDs the cloud price job uses in Firestore.
private const val KROGER_ID = "kroger-01400412"
private const val WALMART_ID = "walmart-2275"

/** One product at one store. Comes from products/{id}.stores or stores/{storeID}/items. */
internal data class Listing(
    val itemId: String,
    val storeId: String,
    val store: String,
    val name: String,
    val size: String?,
    val price: Double?,
    val regularPrice: Double?,
    val onSale: Boolean,
    val unitPrice: Double?,
    val unit: String?,
    val unitPriceText: String?,
    val where: String?,
    val aisle: String?,
    val inStock: Boolean?,
    val imageUrl: String?,
    val pageUrl: String?,
    val matchesProduct: Boolean,
    val active: Boolean,
)

/** One item on the price job's list, from products/{id}. */
internal data class Product(
    val id: String,
    val name: String,
    val searchTerm: String,
    val comparedPer: String?,
    val verdict: String?,
    val cheapest: Listing?,
    val best: List<Listing>,
    val checkedAt: Map<String, Date>,
    val updatedAt: Date?,
) {
    fun bestAt(storeId: String): Listing? = best.firstOrNull { it.storeId == storeId }
}

private data class Store(val id: String, val name: String)

/** What a screen needs besides the data: still loading, offline copy, or an error. */
private data class Loaded<T>(
    val data: T,
    val loading: Boolean = false,
    val fromCache: Boolean = false,
    val error: String? = null,
)

// Firestore hands back plain maps. These read them without crashing on a missing or odd field,
// because the price job adds fields over time and older docs may lack them.
private fun Map<*, *>.str(key: String): String? = (this[key] as? String)?.takeIf { it.isNotBlank() }
private fun Map<*, *>.num(key: String): Double? = (this[key] as? Number)?.toDouble()
private fun Map<*, *>.bool(key: String): Boolean? = this[key] as? Boolean
private fun Any?.asDate(): Date? = when (this) {
    is Timestamp -> toDate()
    is Date -> this
    else -> null
}

/** Kroger sends aisles like "Aisle 17, aisle 17". Show each part once. */
private fun cleanAisle(raw: String?): String? =
    raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?.distinctBy { it.lowercase() }?.joinToString(", ")?.ifBlank { null }

private fun listingFrom(m: Map<*, *>, id: String? = null) = Listing(
    itemId = id ?: m.str("itemID") ?: "",
    storeId = m.str("storeID") ?: "",
    store = m.str("store") ?: "",
    name = m.str("name") ?: "",
    size = m.str("size"),
    price = m.num("price"),
    regularPrice = m.num("regularPrice"),
    onSale = m.bool("onSale") ?: false,
    unitPrice = m.num("unitPrice"),
    unit = m.str("unit"),
    unitPriceText = m.str("unitPriceText"),
    where = m.str("where"),
    aisle = cleanAisle(m.str("aisle")),
    inStock = m.bool("inStock"),
    imageUrl = m.str("imageURL"),
    pageUrl = m.str("pageURL"),
    matchesProduct = m.bool("matchesProduct") ?: true,
    active = m.bool("active") ?: true,
)

internal fun productFrom(id: String, m: Map<String, Any?>): Product {
    val stores = (m["stores"] as? Map<*, *>).orEmpty()
    val order = (m["storeOrder"] as? List<*>).orEmpty().filterIsInstance<String>()
    return Product(
        id = id,
        name = m.str("name") ?: id,
        searchTerm = m.str("searchTerm") ?: "",
        comparedPer = m.str("comparedPer"),
        verdict = m.str("verdict"),
        cheapest = (m["cheapest"] as? Map<*, *>)?.let { listingFrom(it) },
        best = order.mapNotNull { (stores[it] as? Map<*, *>)?.let { s -> listingFrom(s) } },
        checkedAt = (m["checkedAt"] as? Map<*, *>).orEmpty()
            .mapNotNull { (k, v) -> v.asDate()?.let { k.toString() to it } }.toMap(),
        updatedAt = m["updatedAt"].asDate(),
    )
}

/**
 * Kroger and Walmart prices for the same amount of one item. The stores often sell different sizes
 * (bananas by the pound at Kroger, by the banana at Walmart; a 16 oz box of spaghetti vs a 4-pack),
 * so adding sticker prices would compare different amounts. The amount is Kroger's package, and
 * Walmart's price for it comes from Walmart's unit price.
 */
private data class SameAmount(
    val amount: Double,
    val unit: String,
    val kroger: Double,
    val walmart: Double,
    val walmartPackageDiffers: Boolean,
)

private fun Product.sameAmount(): SameAmount? {
    val k = bestAt(KROGER_ID) ?: return null
    val w = bestAt(WALMART_ID) ?: return null
    val kPrice = k.price ?: return null
    val wPrice = w.price ?: return null
    val kUnit = k.unitPrice
    val wUnit = w.unitPrice
    if (kUnit == null || wUnit == null || kUnit <= 0 || k.unit == null || k.unit != w.unit) {
        return SameAmount(1.0, "package", kPrice, wPrice, walmartPackageDiffers = false)
    }
    val amount = kPrice / kUnit
    val differs = abs(wPrice / wUnit - amount) / amount > 0.03
    return SameAmount(amount, k.unit, kPrice, if (differs) wUnit * amount else wPrice, differs)
}

// =====================================================================
// Firestore reads and the phone-only shopping list
// =====================================================================

private class PriceRepository {
    private val db = Firebase.firestore

    // Joseph's placeholder docs from Oct 25. Skip them until they're deleted.
    private val placeholders = setOf("productID", "storeID")

    fun products(): Flow<Loaded<List<Product>>> = callbackFlow {
        val reg = db.collection("products").addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(Loaded(emptyList(), error = err.message ?: "Couldn't read prices."))
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            val list = snap.documents
                .filter { it.id !in placeholders }
                .map { productFrom(it.id, it.data.orEmpty()) }
                .sortedBy { it.name.lowercase() }
            trySend(Loaded(list, fromCache = snap.metadata.isFromCache))
        }
        awaitClose { reg.remove() }
    }

    fun stores(): Flow<Map<String, Store>> = callbackFlow {
        val reg = db.collection("stores").addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            trySend(
                snap.documents.filter { it.id !in placeholders }
                    .associate { it.id to Store(it.id, it.getString("name") ?: it.id) }
            )
        }
        awaitClose { reg.remove() }
    }

    /**
     * Every listing the job kept for one product, per store, cheapest per unit first. Kroger and
     * Walmart always, plus any Google Shopping store that has the product. Items stay in Firestore
     * after a store drops them, so only active ones count.
     */
    fun listings(product: Product): Flow<Map<String, List<Listing>>> = callbackFlow {
        val storeIds = (listOf(KROGER_ID, WALMART_ID) + product.best.map { it.storeId }).distinct()
        val found = mutableMapOf<String, List<Listing>>()
        val regs = storeIds.map { storeId ->
            db.collection("stores").document(storeId).collection("items")
                .whereEqualTo("productID", product.id)
                .addSnapshotListener { snap, _ ->
                    if (snap == null) return@addSnapshotListener
                    found[storeId] = snap.documents
                        .map { listingFrom(it.data.orEmpty(), it.id) }
                        .filter { it.active && it.matchesProduct }
                        .sortedWith(compareBy(nullsLast()) { it.unitPrice })
                    trySend(found.toMap())
                }
        }
        awaitClose { regs.forEach { it.remove() } }
    }
}

/** The user's list: product ID to quantity. Kept on the phone, since the app has no sign-in yet. */
private class ShoppingList(context: Context) {
    private val prefs = context.getSharedPreferences("shopping_list", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(load())
    val items: StateFlow<Map<String, Int>> = _items.asStateFlow()

    fun set(productId: String, quantity: Int) {
        val next = _items.value.toMutableMap()
        if (quantity <= 0) next.remove(productId) else next[productId] = quantity
        _items.value = next
        prefs.edit().putString("items", next.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()
    }

    private fun load(): Map<String, Int> =
        prefs.getString("items", "").orEmpty().split(";").mapNotNull { part ->
            val bits = part.split("=")
            if (bits.size != 2) return@mapNotNull null
            bits[1].toIntOrNull()?.let { bits[0] to it }
        }.toMap()
}

// =====================================================================
// Product photos and icons (built here so the app needs no image library or icon files)
// =====================================================================

private object Photos {
    private val cache = LruCache<String, ImageBitmap>(100)

    // Walmart's photos are full size (the milk jug is 216 KB). Its image server resizes on request,
    // which brings that one down to 5 KB. Kroger's "medium" photos are already small.
    private fun smaller(url: String) =
        if ("walmartimages.com" in url && '?' !in url) "$url?odnHeight=200&odnWidth=200&odnBg=FFFFFF" else url

    suspend fun load(url: String): ImageBitmap? {
        cache.get(url)?.let { return it }
        val img = withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL(smaller(url)).openConnection() as HttpURLConnection
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                conn.setRequestProperty("User-Agent", "CartSmart/1.0")
                val bytes = conn.inputStream.use { it.readBytes() }
                // Google Shopping photos can still be large. Shrink them before decoding to save memory.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 300) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
        }
        if (img != null) cache.put(url, img)
        return img
    }
}

@Composable
private fun ProductImage(url: String?, size: Dp) {
    val img by produceState<ImageBitmap?>(null, url) { value = url?.let { Photos.load(it) } }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        img?.let { Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
    }
}

/** Material Symbols shapes (Apache 2.0), drawn from their SVG paths. */
private object Icons {
    private fun icon(path: String) = ImageVector.Builder(
        defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    ).addPath(addPathNodes(path), fill = SolidColor(Color.Black)).build()

    val back by lazy { icon("M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z") }
    val prices by lazy { icon("M21.41,11.58l-9,-9C12.05,2.22 11.55,2 11,2H4c-1.1,0 -2,0.9 -2,2v7c0,0.55 0.22,1.05 0.59,1.42l9,9c0.36,0.36 0.86,0.58 1.41,0.58 0.55,0 1.05,-0.22 1.41,-0.59l7,-7c0.37,-0.36 0.59,-0.86 0.59,-1.41 0,-0.55 -0.23,-1.06 -0.59,-1.42zM5.5,7C4.67,7 4,6.33 4,5.5S4.67,4 5.5,4 7,4.67 7,5.5 6.33,7 5.5,7z") }
    val cart by lazy { icon("M7,18c-1.1,0 -1.99,0.9 -1.99,2S5.9,22 7,22s2,-0.9 2,-2 -0.9,-2 -2,-2zM1,2v2h2l3.6,7.59 -1.35,2.45c-0.16,0.28 -0.25,0.61 -0.25,0.96 0,1.1 0.9,2 2,2h12v-2H7.42c-0.14,0 -0.25,-0.11 -0.25,-0.25l0.03,-0.12 0.9,-1.63h7.45c0.75,0 1.41,-0.41 1.75,-1.03l3.58,-6.49A1.003,1.003 0,0 0,20 4H5.21l-0.94,-2H1zM17,18c-1.1,0 -1.99,0.9 -1.99,2s0.89,2 1.99,2 2,-0.9 2,-2 -0.9,-2 -2,-2z") }
    val board by lazy { icon("M20,2H4c-1.1,0 -1.99,0.9 -1.99,2L2,22l4,-4h14c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2zM6,9h12v2H6V9zM14,14H6v-2h8v2zM18,8H6V6h12v2z") }
}

// =====================================================================
// Shared bits
// =====================================================================

private fun money(v: Double?): String = if (v == null) "-" else String.format(Locale.US, "$%.2f", v)

private fun ago(d: Date?): String? = d?.let {
    DateUtils.getRelativeTimeSpanString(it.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
}

/** Key in products/{id}.checkedAt for a store: kroger, walmart, or google for the rest. */
private fun sourceKey(storeId: String) = when (storeId) {
    KROGER_ID -> "kroger"
    WALMART_ID -> "walmart"
    else -> "google"
}

/** Kroger first, then Walmart, then the Google Shopping stores. */
private fun storeRank(storeId: String) = when (storeId) {
    KROGER_ID -> 0
    WALMART_ID -> 1
    else -> 2
}

@Composable
private fun PriceLine(l: Listing) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(money(l.price), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val regular = l.regularPrice
        if (l.onSale && regular != null && l.price != null && regular > l.price) {
            Text(
                money(regular),
                style = MaterialTheme.typography.bodySmall,
                textDecoration = TextDecoration.LineThrough,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        l.unitPriceText?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuantityStepper(quantity: Int, onQuantity: (Int) -> Unit, label: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        label?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp)) }
        TextButton(onClick = { onQuantity(quantity - 1) }) { Text("-", style = MaterialTheme.typography.titleMedium) }
        Text("$quantity", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { onQuantity(quantity + 1) }) { Text("+", style = MaterialTheme.typography.titleMedium) }
    }
}

// =====================================================================
// Prices tab
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductListScreen(
    state: Loaded<List<Product>>,
    query: String,
    onQuery: (String) -> Unit,
    list: Map<String, Int>,
    onOpen: (String) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onExit: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onExit) { Icon(Icons.back, contentDescription = "Back") }
            },
            title = {
                Column {
                    Text("Price Comparison")
                    Text(statusLine(state), style = MaterialTheme.typography.bodySmall)
                }
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Search ${state.data.size} items") },
            singleLine = true,
            trailingIcon = if (query.isEmpty()) null else {
                { TextButton(onClick = { onQuery("") }) { Text("Clear") } }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("search"),
        )
        val shown = state.data.filter { matches(it, query) }
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null && state.data.isEmpty() ->
                Text("Couldn't load prices: ${state.error}", Modifier.padding(16.dp))
            shown.isEmpty() ->
                Text("No items match \"$query\".", Modifier.padding(16.dp))
            else -> LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(shown, key = { it.id }) { p ->
                    Column {
                        ProductRow(p, list[p.id] ?: 0, onOpen, onQuantity)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

private fun statusLine(state: Loaded<List<Product>>): String {
    if (state.loading) return "Loading prices"
    if (state.fromCache) return "Offline, showing saved prices"
    val newest = state.data.mapNotNull { it.updatedAt }.maxOrNull()
    return listOfNotNull("Oxford, OH", ago(newest)?.let { "updated $it" }).joinToString(", ")
}

/** Every word typed must appear in the item's name or search term ("whole milk", "pb"). */
private fun matches(p: Product, query: String): Boolean {
    val words = query.lowercase().split(" ").filter { it.isNotBlank() }
    val text = "${p.name} ${p.searchTerm}".lowercase()
    return words.all { it in text }
}

@Composable
private fun ProductRow(p: Product, quantity: Int, onOpen: (String) -> Unit, onQuantity: (String, Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(p.id) }
            .testTag("product")
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        ProductImage(p.cheapest?.imageUrl, 56.dp)
        Column(Modifier.weight(1f)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                p.verdict ?: "No store had a listing that fits.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            p.cheapest?.let {
                Text(money(it.price), style = MaterialTheme.typography.titleMedium)
                Text(it.store, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(
                onClick = { onQuantity(p.id, if (quantity == 0) 1 else 0) },
                modifier = Modifier.testTag("addButton"),
            ) { Text(if (quantity == 0) "Add" else "Remove") }
        }
    }
}

// =====================================================================
// Item page
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDetailScreen(
    product: Product,
    stores: Map<String, Store>,
    quantity: Int,
    listingsFlow: Flow<Map<String, List<Listing>>>,
    onQuantity: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val listings by listingsFlow.collectAsState(initial = null)
    val expanded = remember(product.id) { mutableStateMapOf<String, Boolean>() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.back, contentDescription = "Back") }
            },
            title = { Text(product.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text(product.verdict ?: "No store had a listing that fits.", style = MaterialTheme.typography.titleMedium)
                    product.comparedPer?.let {
                        Text("Compared $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                if (quantity == 0) {
                    Button(onClick = { onQuantity(1) }, modifier = Modifier.testTag("addToList")) { Text("Add to list") }
                } else {
                    QuantityStepper(quantity, onQuantity, label = "On your list")
                }
            }
            items(product.best.sortedBy { storeRank(it.storeId) }, key = { "best-" + it.storeId }) { l ->
                BestCard(l, product)
            }

            val all = listings.orEmpty().entries.filter { it.value.size > 1 }.sortedBy { storeRank(it.key) }
            for ((storeId, rows) in all) {
                val open = expanded[storeId] == true
                item(key = "head-$storeId") {
                    Column {
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "All ${stores[storeId]?.name ?: rows.first().store} listings (${rows.size})",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { expanded[storeId] = !open }) { Text(if (open) "Hide" else "Show") }
                        }
                    }
                }
                if (open) {
                    items(rows, key = { "row-" + it.itemId }) { l -> ListingRow(l) }
                }
            }
        }
    }
}

@Composable
private fun BestCard(l: Listing, product: Product) {
    val uri = LocalUriHandler.current
    Card(Modifier.fillMaxWidth().testTag("listing")) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProductImage(l.imageUrl, 72.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull(l.store, l.where).joinToString(", "),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(l.name, style = MaterialTheme.typography.bodyMedium)
                l.size?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                PriceLine(l)
                val extra = listOfNotNull(
                    l.aisle,
                    if (l.inStock == false) "Out of stock" else null,
                    ago(product.checkedAt[sourceKey(l.storeId)])?.let { "checked $it" },
                )
                if (extra.isNotEmpty()) {
                    Text(
                        extra.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                l.pageUrl?.let { url ->
                    TextButton(onClick = { uri.openUri(url) }, contentPadding = PaddingValues(0.dp)) { Text("Store page") }
                }
            }
        }
    }
}

@Composable
private fun ListingRow(l: Listing) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        ProductImage(l.imageUrl, 40.dp)
        Column(Modifier.weight(1f)) {
            Text(l.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(l.size, l.aisle).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(money(l.price), style = MaterialTheme.typography.bodyMedium)
            l.unitPriceText?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

// =====================================================================
// My list tab
// =====================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoppingListScreen(
    products: List<Product>,
    list: Map<String, Int>,
    onQuantity: (String, Int) -> Unit,
    onOpen: (String) -> Unit,
    onExit: () -> Unit,
) {
    val rows = products.filter { it.id in list }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onExit) { Icon(Icons.back, contentDescription = "Back") }
            },
            title = { Text("My list") },
        )
        if (rows.isEmpty()) {
            Text("Your list is empty. Add items from Prices.", Modifier.padding(16.dp))
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Totals(rows, list) }
                items(rows, key = { it.id }) { p ->
                    Column {
                        ListRow(p, list[p.id] ?: 0, onQuantity, onOpen)
                        HorizontalDivider(Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }
}

/**
 * Totals only count items both stores carry, priced for the same amount at each (see SameAmount),
 * so the two numbers buy the same groceries.
 */
@Composable
private fun Totals(rows: List<Product>, list: Map<String, Int>) {
    val both = rows.mapNotNull { p -> p.sameAmount()?.let { p to it } }
    val qty = { p: Product -> list[p.id] ?: 0 }
    val kroger = both.sumOf { (p, s) -> s.kroger * qty(p) }
    val walmart = both.sumOf { (p, s) -> s.walmart * qty(p) }
    val split = both.sumOf { (p, s) -> min(s.kroger, s.walmart) * qty(p) }
    val left = rows - both.map { it.first }.toSet()

    Card(Modifier.fillMaxWidth().testTag("totals")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth()) {
                StoreTotal("Kroger", kroger, cheaper = both.isNotEmpty() && kroger < walmart, Modifier.weight(1f))
                StoreTotal("Walmart", walmart, cheaper = both.isNotEmpty() && walmart < kroger, Modifier.weight(1f))
            }
            if (both.isNotEmpty()) {
                val diff = abs(kroger - walmart)
                Text(
                    when {
                        diff < 0.005 -> "Same total at both stores."
                        kroger < walmart -> "Kroger is ${money(diff)} less for this list."
                        else -> "Walmart is ${money(diff)} less for this list."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (split < min(kroger, walmart) - 0.005) {
                    Text("Each item where it's cheaper: ${money(split)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (left.isNotEmpty()) {
                Text(
                    "Not in the totals (only one store has a listing): " + left.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StoreTotal(store: String, total: Double, cheaper: Boolean, modifier: Modifier) {
    Column(modifier) {
        Text(store, style = MaterialTheme.typography.labelLarge)
        Text(
            money(total),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = if (cheaper) FontWeight.Bold else FontWeight.Normal,
            color = if (cheaper) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ListRow(p: Product, quantity: Int, onQuantity: (String, Int) -> Unit, onOpen: (String) -> Unit) {
    val k = p.bestAt(KROGER_ID)
    val w = p.bestAt(WALMART_ID)
    val same = p.sameAmount()
    Column(Modifier.fillMaxWidth().clickable { onOpen(p.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            QuantityStepper(quantity, { onQuantity(p.id, it) })
        }
        if (same == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StorePrice("Kroger", k?.price, bold = false)
                StorePrice("Walmart", w?.price, bold = false)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    if (same.unit == "package") k?.size ?: "1 package" else amountText(same.amount, same.unit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StorePrice("Kroger", same.kroger, bold = same.kroger < same.walmart)
                StorePrice("Walmart", same.walmart, bold = same.walmart < same.kroger)
            }
            if (same.walmartPackageDiffers && w != null) {
                Text(
                    "Walmart sells ${w.size ?: "a different size"} for ${money(w.price)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** "1 lb", "16 oz", "12 ct", "128 fl oz". Rounds off the drift from rounded unit prices. */
private fun amountText(amount: Double, unit: String): String {
    val nearest = Math.round(amount)
    val shown = if (nearest > 0 && abs(amount - nearest) / amount < 0.02) nearest.toString()
    else String.format(Locale.US, "%.1f", amount)
    return if (unit == "each" && shown != "1") "$shown ct" else "$shown $unit"
}

@Composable
private fun StorePrice(store: String, price: Double?, bold: Boolean) {
    Text(
        if (price == null) "$store: none" else "$store ${money(price)}",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}
