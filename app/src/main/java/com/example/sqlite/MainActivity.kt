package com.example.sqlite

import android.content.ContentValues
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp


// Data class to hold user data, making it easier to manage.
data class User(val id: Int, val name: String, val age: Int, val gender: String)

class MainActivity : ComponentActivity() {
    // Lazy initialize the dbHelper so it's only created when first needed.
    private val dbHelper by lazy { DatabaseHelper(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Pass the dbHelper instance to the main screen.
                    UserListScreen(dbHelper)
                }
            }
        }
    }
}

// --- TOP-LEVEL HELPER FUNCTIONS FOR DATABASE OPERATIONS ---

// Function to CREATE a new user in the database.
private fun addUserToDatabase(dbHelper: DatabaseHelper, name: String, age: Int, gender: String) {
    if (name.isBlank() || gender.isBlank() || age <= 0) {
        Log.w("Database", "Attempted to add invalid user data.")
        return // Do not add empty or invalid data
    }
    val db = dbHelper.writableDatabase
    val values = ContentValues().apply {
        put(DatabaseHelper.NAME, name)
        put(DatabaseHelper.AGE, age)
        put(DatabaseHelper.GENDER, gender)
    }
    db.insert(DatabaseHelper.TABLE_NAME, null, values)
    db.close()
    Log.d("Database", "New user added: $name")
}

// Function to READ all users from the database.
private fun getUsersFromDatabase(dbHelper: DatabaseHelper): List<User> {
    val userList = mutableListOf<User>()
    val db = dbHelper.readableDatabase
    val cursor = db.query(
        DatabaseHelper.TABLE_NAME, null, null, null, null, null,
        "${DatabaseHelper.ID} DESC" // Order by ID descending to show newest first
    )

    with(cursor) {
        while (moveToNext()) {
            val id = getInt(getColumnIndexOrThrow(DatabaseHelper.ID))
            val name = getString(getColumnIndexOrThrow(DatabaseHelper.NAME))
            val age = getInt(getColumnIndexOrThrow(DatabaseHelper.AGE))
            val gender = getString(getColumnIndexOrThrow(DatabaseHelper.GENDER))
            userList.add(User(id, name, age, gender))
        }
    }
    cursor.close()
    db.close()
    return userList
}

// Function to DELETE a user from the database by their ID.
private fun deleteUserFromDatabase(dbHelper: DatabaseHelper, userId: Int) {
    val db = dbHelper.writableDatabase
    val selection = "${DatabaseHelper.ID} = ?"
    val selectionArgs = arrayOf(userId.toString())
    val deletedRows = db.delete(DatabaseHelper.TABLE_NAME, selection, selectionArgs)
    db.close()
    if (deletedRows > 0) {
        Log.d("Database", "User with ID $userId deleted successfully.")
    } else {
        Log.w("Database", "User with ID $userId not found for deletion.")
    }
}


// Function to UPDATE an existing user in the database.
private fun updateUserInDatabase(dbHelper: DatabaseHelper, user: User) {
    val db = dbHelper.writableDatabase
    val values = android.content.ContentValues().apply {
        put(DatabaseHelper.NAME, user.name)
        put(DatabaseHelper.AGE, user.age)
        put(DatabaseHelper.GENDER, user.gender)
    }
    val selection = "${DatabaseHelper.ID} = ?"
    val selectionArgs = arrayOf(user.id.toString())
    val count = db.update(DatabaseHelper.TABLE_NAME, values, selection, selectionArgs)
    db.close()
    if (count > 0) {
        Log.d("Database", "User with ID ${user.id} updated successfully.")
    }
}

// --- COMPOSABLE FUNCTIONS ---

// Main screen Composable, containing the input form and the user list.
@Composable
fun UserListScreen(dbHelper: DatabaseHelper) {
    // --- STATE MANAGEMENT ---
    // Holds the list of users displayed on the screen.
    var users by remember { mutableStateOf(listOf<User>()) }
    // State for the input fields for adding a new user.
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    // Holds the user object when the edit button is clicked, triggering the dialog.
    var userToEdit by remember { mutableStateOf<User?>(null) }

    // --- HELPER FUNCTION ---
    // Function to refresh the user list from the database.
    val refreshUsers = {
        users = getUsersFromDatabase(dbHelper)
    }

    // --- SIDE EFFECTS ---
    // Load the initial data when the composable is first displayed.
    LaunchedEffect(Unit) {
        refreshUsers()
    }

    // --- UI DIALOG ---
    // Show the EditUserDialog if userToEdit is not null.
    userToEdit?.let { user ->
        EditUserDialog(
            user = user,
            onDismiss = { userToEdit = null }, // Close the dialog
            onConfirm = { updatedUser ->
                updateUserInDatabase(dbHelper, updatedUser)
                refreshUsers() // Refresh the user list
                userToEdit = null // Close the dialog
            }
        )
    }

    // --- UI LAYOUT ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // --- FORM FOR ADDING/EDITING A USER ---
        Text("Add New User", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = age,
            onValueChange = { age = it },
            label = { Text("Age") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = gender,
            onValueChange = { gender = it },
            label = { Text("Gender") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                addUserToDatabase(dbHelper, name, age.toIntOrNull() ?: 0, gender)
                refreshUsers() // Refresh the list to show the new user
                // Clear the input fields after saving
                name = ""
                age = ""
                gender = ""
            },
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Save")
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        // --- LIST OF USERS ---
        Text("User List", style = MaterialTheme.typography.headlineMedium)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp) // Adds space between cards
        ) {
            items(users, key = { it.id }) { user ->
                UserItem(
                    user = user,
                    onEdit = { userToEdit = user }, // Set the user to be edited
                    onDelete = {
                        deleteUserFromDatabase(dbHelper, user.id)
                        refreshUsers() // Refresh the list after deleting
                    }
                )
            }
        }
    }
}

// Composable for displaying a single user item in a Card.
@Composable
fun UserItem(user: User, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Column for text (Name, Age, Gender)
            Column(modifier = Modifier.weight(1f)) {
                Text("Name: ${user.name}", style = MaterialTheme.typography.bodyLarge)
                Text("Age: ${user.age}", style = MaterialTheme.typography.bodySmall)
                Text("Gender: ${user.gender}", style = MaterialTheme.typography.bodySmall)
            }

            // --- ACTION BUTTONS ---
            // Edit Button with Icon
            IconButton(onClick = onEdit) { // Call onEdit when clicked
                Icon(Icons.Default.Edit, contentDescription = "Edit User")
            }

            // Delete Button with Icon
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete User")
            }
        }
    }
}


// Composable for the Edit User dialog.
@Composable
fun EditUserDialog(
    user: User,
    onDismiss: () -> Unit,
    onConfirm: (User) -> Unit
) {
    // State to hold changes in the dialog's input fields
    var name by remember { mutableStateOf(user.name) }
    var age by remember { mutableStateOf(user.age.toString()) }
    var gender by remember { mutableStateOf(user.gender) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit User") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it },
                    label = { Text("Age") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = gender,
                    onValueChange = { gender = it },
                    label = { Text("Gender") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedUser = user.copy(
                        name = name,
                        age = age.toIntOrNull() ?: user.age,
                        gender = gender
                    )
                    onConfirm(updatedUser)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}