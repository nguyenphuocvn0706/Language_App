# Utilities API Reference Guide

## Quick Reference

### ImageLoaderUtil
Centralized Glide image loading with error handling.

**Function Signatures:**
```kotlin
// Load single image
fun loadImage(
    activity: Activity,
    imageUrl: String,
    imageView: ImageView?,
    fallbackDrawable: Int? = null
)

// Load multiple images
fun loadImages(
    activity: Activity,
    imageConfigs: List<Pair<ImageView?, String>>
)

// Clear cache
fun clearCache(activity: Activity)
```

**Parameters:**
- `activity`: The Activity context (required for Glide.with())
- `imageUrl`: URL of the image to load
- `imageView`: Target ImageView (null-safe)
- `fallbackDrawable`: Optional fallback drawable resource ID if load fails

**Example:**
```kotlin
val imageView = findViewById<ImageView>(R.id.myImage)
ImageLoaderUtil.loadImage(this, "https://example.com/photo.png", imageView, R.drawable.placeholder)
```

---

### ButtonManagerUtil
Setup and manage button click listeners.

**Function Signatures:**
```kotlin
// Setup multiple buttons at once
fun setupButtons(
    activity: Activity,
    buttonConfigs: Map<Int, () -> Unit>
)

// Setup single button
fun setupButton(
    activity: Activity,
    buttonId: Int,
    callback: () -> Unit
)

// Remove button listener
fun removeButtonListener(
    activity: Activity,
    buttonId: Int
)
```

**Parameters:**
- `activity`: The Activity context
- `buttonConfigs`: Map of button resource ID to click callback function
- `buttonId`: Single button resource ID
- `callback`: Lambda function to execute on click

**Example:**
```kotlin
val buttons = mapOf(
    R.id.submitBtn to { submitForm() },
    R.id.cancelBtn to { finish() },
    R.id.deleteBtn to { confirmDelete() }
)
ButtonManagerUtil.setupButtons(this, buttons)
```

---

### InputManagerUtil
Handle EditText state management and text change tracking.

**Function Signatures:**
```kotlin
// Setup TextWatcher on EditText
fun setupTextWatcher(
    activity: Activity,
    editTextId: Int,
    onTextChanged: (String) -> Unit
)

// Setup multiple TextWatchers
fun setupTextWatchers(
    activity: Activity,
    editTextConfigs: Map<Int, (String) -> Unit>
)

// Get current text value
fun getTextValue(activity: Activity, editTextId: Int): String

// Set text value programmatically
fun setTextValue(activity: Activity, editTextId: Int, text: String)
```

**Parameters:**
- `activity`: The Activity context
- `editTextId`: EditText resource ID
- `onTextChanged`: Callback function receiving new text value
- `editTextConfigs`: Map of EditText ID to text change callback
- `text`: Text to set in EditText

**Example:**
```kotlin
InputManagerUtil.setupTextWatcher(this, R.id.searchInput) { searchText ->
    performSearch(searchText)
}

// Get value later
val currentSearch = InputManagerUtil.getTextValue(this, R.id.searchInput)
```

---

### UIBinderUtil
Safe view binding with null checking and error handling.

**Function Signatures:**
```kotlin
// Find single view safely
fun <T : View> findViewById(activity: Activity, viewId: Int): T?

// Find multiple views
fun bindMultipleViews(
    activity: Activity,
    vararg viewIds: Int
): Map<Int, View?>
```

**Parameters:**
- `activity`: The Activity context
- `viewId`: Single view resource ID
- `viewIds`: Multiple view resource IDs (varargs)

**Return Values:**
- Single: View object if found, null otherwise
- Multiple: Map of viewId to View (null for missing views)

**Example:**
```kotlin
val button: View? = UIBinderUtil.findViewById(this, R.id.myButton)
button?.setOnClickListener { handleClick() }

val views = UIBinderUtil.bindMultipleViews(this, R.id.view1, R.id.view2, R.id.view3)
```

---

### BaseActivity
Abstract base Activity class for common lifecycle logic.

**Abstract Method:**
```kotlin
// Subclasses must implement
protected abstract fun setupUI()

// Lifecycle method to call from subclasses
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_layout)  // Must do this before setupUI()
}
```

**Helper Methods:**
```kotlin
// Log activity lifecycle events
protected fun logLifecycle(message: String)
```

**Example:**
```kotlin
class MyActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.my_layout)
    }
    
    override fun setupUI() {
        logLifecycle("UI setup started")
        // Initialize all UI components here
    }
}
```

---

### ErrorHandler
Centralized error logging and handling.

**Function Signatures:**
```kotlin
// Log error with optional user message
fun logError(
    tag: String,
    message: String,
    exception: Exception? = null,
    showUserMessage: Boolean = false,
    activity: Activity? = null
)

// Log warning
fun logWarning(tag: String, message: String)

// Log debug info
fun logDebug(tag: String, message: String)

// Handle specific error types
fun handleViewNotFound(activity: Activity, viewId: Int, viewType: String = "View")
fun handleImageLoadError(imageUrl: String, exception: Exception)
fun handleInputError(fieldName: String, errorMessage: String)
```

**Example:**
```kotlin
try {
    // some operation
} catch (e: Exception) {
    ErrorHandler.logError("MyTag", "Operation failed", e, showUserMessage = true, activity = this)
}
```

---

### InputManagerUtil - Text State Management

**Getting Text Values:**
```kotlin
val email = InputManagerUtil.getTextValue(this, R.id.emailInput)
val password = InputManagerUtil.getTextValue(this, R.id.passwordInput)
validateCredentials(email, password)
```

**Setting Text Values:**
```kotlin
InputManagerUtil.setTextValue(this, R.id.nameInput, "John Doe")
```

**Batch Setup:**
```kotlin
val inputConfigs = mapOf(
    R.id.firstName to { text -> firstName = text },
    R.id.lastName to { text -> lastName = text },
    R.id.email to { text -> email = text }
)
InputManagerUtil.setupTextWatchers(this, inputConfigs)
```

---

### ViewStateManager (Optional)
Save/restore EditText state across configuration changes.

**Function Signatures:**
```kotlin
// Save EditText state to Bundle
fun saveEditTextState(
    outState: Bundle,
    activity: Activity,
    vararg editTextIds: Int
)

// Restore EditText state from Bundle
fun restoreEditTextState(
    savedState: Bundle?,
    activity: Activity,
    vararg editTextIds: Int
)
```

**Example:**
```kotlin
override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    ViewStateManager.saveEditTextState(outState, this, R.id.input1, R.id.input2)
}

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.my_layout)
    ViewStateManager.restoreEditTextState(savedInstanceState, this, R.id.input1, R.id.input2)
}
```

---

### AnalyticsLogger (Optional)
Track user interactions for analytics.

**Function Signatures:**
```kotlin
// Log button click
fun logButtonClick(
    activityName: String,
    buttonId: Int,
    metadata: String = ""
)

// Log text input change
fun logInputChange(
    activityName: String,
    fieldId: Int,
    textLength: Int
)

// Log image load
fun logImageLoad(
    activityName: String,
    imageViewId: Int,
    imageUrl: String,
    success: Boolean
)

// Log screen view
fun logScreenView(activityName: String)
```

**Example:**
```kotlin
ButtonManagerUtil.setupButtons(this, mapOf(
    R.id.submitBtn to {
        AnalyticsLogger.logButtonClick(this.javaClass.simpleName, R.id.submitBtn, "form_submitted")
        submitForm()
    }
))
```

---

### PerformanceMonitor (Optional)
Track operation durations for performance analysis.

**Function Signatures:**
```kotlin
// Start timing an operation
fun startOperation(operationId: String, operationName: String = "")

// End timing and log duration
fun endOperation(
    operationId: String,
    warningThresholdMs: Long = 500
)

// Log specific image load duration
fun logImageLoadDuration(imageUrl: String, durationMs: Long)

// Log view binding duration
fun logViewBindingDuration(viewId: Int, durationMs: Long)

// Clear all tracked operations
fun clearAll()
```

**Example:**
```kotlin
override fun setupUI() {
    PerformanceMonitor.startOperation("load_images", "Loading all images")
    loadAllImages()
    PerformanceMonitor.endOperation("load_images", warningThresholdMs = 1000)
}
```

---

## Common Patterns

### Pattern 1: Full Activity Setup
```kotlin
class MyActivity : BaseActivity() {
    private var searchQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my)
    }

    override fun setupUI() {
        // Load images
        val imageView = findViewById<ImageView>(R.id.headerImage)
        ImageLoaderUtil.loadImage(this, "https://example.com/header.png", imageView)

        // Setup inputs
        InputManagerUtil.setupTextWatcher(this, R.id.searchInput) { text ->
            searchQuery = text
        }

        // Setup buttons
        ButtonManagerUtil.setupButtons(this, mapOf(
            R.id.searchBtn to { performSearch() },
            R.id.clearBtn to { clearSearch() }
        ))
    }

    private fun performSearch() {
        logLifecycle("Performing search: $searchQuery")
    }

    private fun clearSearch() {
        InputManagerUtil.setTextValue(this, R.id.searchInput, "")
        searchQuery = ""
    }
}
```

### Pattern 2: Error-Safe Image Loading
```kotlin
override fun setupUI() {
    val images = listOf(
        R.id.image1 to "https://example.com/img1.png",
        R.id.image2 to "https://example.com/img2.png",
        R.id.image3 to "https://example.com/img3.png"
    )

    for ((viewId, url) in images) {
        val imageView = findViewById<ImageView>(viewId)
        ImageLoaderUtil.loadImage(this, url, imageView, R.drawable.placeholder)
    }
}
```

### Pattern 3: Form with Multiple Inputs
```kotlin
private var formData = mutableMapOf<String, String>()

override fun setupUI() {
    val inputConfigs = mapOf(
        R.id.nameInput to { text -> formData["name"] = text },
        R.id.emailInput to { text -> formData["email"] = text },
        R.id.phoneInput to { text -> formData["phone"] = text }
    )
    InputManagerUtil.setupTextWatchers(this, inputConfigs)

    ButtonManagerUtil.setupButton(this, R.id.submitBtn) {
        if (isFormValid()) submitForm(formData)
    }
}

private fun isFormValid(): Boolean = formData["name"]?.isNotEmpty() == true
```

---

## Troubleshooting

**Issue**: "View with ID X not found"
- **Cause**: View doesn't exist in layout or wrong activity layout set
- **Solution**: Check layout XML, verify view IDs match, confirm setContentView() called

**Issue**: Image doesn't load
- **Cause**: Invalid URL, network error, or ImageView is null
- **Solution**: Check URL validity, provide fallback drawable, verify ImageView exists

**Issue**: Button clicks don't trigger
- **Cause**: Button not found or listener not set
- **Solution**: Verify button ID in layout, ensure setupButtons() called in setupUI()

**Issue**: EditText changes not tracked
- **Cause**: TextWatcher setup failed or EditText not found
- **Solution**: Verify EditText ID, check for errors in logcat, confirm setupUI() execution

---

## Best Practices

1. **Always provide fallback drawables** for images
2. **Use consistent naming** for callback methods
3. **Log lifecycle events** in setupUI() for debugging
4. **Handle null views gracefully** with UIBinderUtil
5. **Group related UI setup** (images, buttons, inputs)
6. **Test utilities independently** with unit tests
7. **Monitor performance** with PerformanceMonitor in production
8. **Clear resources** in onDestroy() via BaseActivity

---

**Version**: 1.0
**Last Updated**: 2024