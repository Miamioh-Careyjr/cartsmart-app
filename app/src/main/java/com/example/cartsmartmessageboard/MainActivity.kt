

package com.example.cartsmartmessageboard


import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
            PlaceholderPage("Price comparison", navController)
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
