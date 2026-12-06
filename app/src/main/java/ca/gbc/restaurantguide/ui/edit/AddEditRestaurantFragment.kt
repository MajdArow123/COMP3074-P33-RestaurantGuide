package ca.gbc.restaurantguide.ui.edit

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import ca.gbc.restaurantguide.R
import ca.gbc.restaurantguide.model.Restaurant
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

/**
 * Form to create a new restaurant or edit an existing one.
 * Extra phone fields can be removed with their ✕ button, and pressing Back with unsaved
 * changes asks "Discard changes?" first.
 */
class AddEditRestaurantFragment : Fragment(R.layout.fragment_add_edit_restaurant) {

    private val viewModel: AddEditViewModel by viewModels { AddEditViewModel.Factory }
    private val isEditing get() = viewModel.isEditing

    private lateinit var nameLayout: TextInputLayout
    private lateinit var nameInput: TextInputEditText
    private lateinit var addressLayout: TextInputLayout
    private lateinit var addressInput: TextInputEditText
    private lateinit var formatButton: MaterialButton
    private lateinit var formatProgress: LinearProgressIndicator
    private lateinit var phonesContainer: LinearLayout
    private lateinit var tagGroup: ChipGroup
    private lateinit var newTagInput: TextInputEditText
    private lateinit var ratingBar: RatingBar
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var saveButton: MaterialButton
    private var discardDialog: AlertDialog? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        nameLayout = view.findViewById(R.id.layout_name)
        nameInput = view.findViewById(R.id.input_name)
        addressLayout = view.findViewById(R.id.layout_address)
        addressInput = view.findViewById(R.id.input_address)
        formatButton = view.findViewById(R.id.button_format_address)
        formatProgress = view.findViewById(R.id.progress_format)
        phonesContainer = view.findViewById(R.id.container_phones)
        tagGroup = view.findViewById(R.id.chip_group_tags)
        newTagInput = view.findViewById(R.id.input_new_tag)
        ratingBar = view.findViewById(R.id.rating_bar)
        descriptionInput = view.findViewById(R.id.input_description)
        saveButton = view.findViewById(R.id.button_save)

        (requireActivity() as AppCompatActivity).supportActionBar?.title =
            getString(if (isEditing) R.string.title_edit_restaurant else R.string.title_add_restaurant)

        if (savedInstanceState == null) {
            // First time: load the restaurant and the tags from the database. Save stays
            // disabled until the form is filled so an empty form cannot be saved by mistake.
            saveButton.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val form = viewModel.loadForm()
                fillForm(form.restaurant, form.allTags)
                viewModel.initialSnapshot = formSnapshot()
                saveButton.isEnabled = true
            }
        } else {
            // After rotation the text fields restore themselves; we restore phones and tags
            restoreDynamicFields(savedInstanceState)
        }

        formatButton.setOnClickListener { formatAddress() }
        view.findViewById<MaterialButton>(R.id.button_add_phone).setOnClickListener { addPhoneField("") }
        view.findViewById<MaterialButton>(R.id.button_add_tag).setOnClickListener { addNewTag() }
        saveButton.setOnClickListener { save() }

        // Back button / back gesture (the toolbar arrow goes through here too, see MainActivity)
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (hasUnsavedChanges()) confirmDiscard() else leaveScreen()
                }
            }
        )
    }

    /**
     * Everything the user can change in the form, as one string. Two snapshots are equal
     * only if nothing was changed (phones and tags in the same order, same rating, ...).
     */
    private fun formSnapshot(): String {
        val phones = phonesContainer.children
            .map { it.findViewById<TextInputEditText>(R.id.input_phone).text?.toString()?.trim().orEmpty() }
            .filter { it.isNotEmpty() }
            .joinToString("|")
        val tags = tagGroup.children.filterIsInstance<Chip>()
            .filter { it.isChecked }
            .joinToString("|") { it.text.toString() }
        return listOf(
            nameInput.text?.toString()?.trim().orEmpty(),
            addressInput.text?.toString()?.trim().orEmpty(),
            descriptionInput.text?.toString()?.trim().orEmpty(),
            ratingBar.rating.toString(),
            phones,
            tags
        ).joinToString("\n")
    }

    private fun hasUnsavedChanges(): Boolean {
        val initial = viewModel.initialSnapshot ?: return false // form still loading
        return formSnapshot() != initial
    }

    private fun confirmDiscard() {
        if (discardDialog?.isShowing == true) return // double tap on Back
        discardDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.discard_title)
            .setMessage(R.string.discard_message)
            .setNegativeButton(R.string.keep_editing, null)
            .setPositiveButton(R.string.discard) { _, _ -> leaveScreen() }
            .show()
    }

    /** Closes the form once; ignored if this screen is no longer on top. */
    private fun leaveScreen() {
        if (view == null) return
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.addEditRestaurantFragment) {
            navController.navigateUp()
        }
    }

    override fun onDestroyView() {
        // Close the dialog with the screen (e.g. on rotation) so it does not leak
        discardDialog?.dismiss()
        discardDialog = null
        super.onDestroyView()
    }

    private fun fillForm(restaurant: Restaurant?, allTags: List<String>) {
        nameInput.setText(restaurant?.name.orEmpty())
        addressInput.setText(restaurant?.address.orEmpty())
        descriptionInput.setText(restaurant?.description.orEmpty())
        ratingBar.rating = restaurant?.rating ?: 0f

        phonesContainer.removeAllViews()
        val phones = restaurant?.phones.orEmpty()
        if (phones.isEmpty()) addPhoneField("") else phones.forEach { addPhoneField(it) }

        // Show every known tag; check the ones this restaurant already has
        tagGroup.removeAllViews()
        val selected = restaurant?.tags.orEmpty()
        for (tag in allTags) {
            addTagChip(tag, checked = selected.any { it.equals(tag, ignoreCase = true) })
        }
    }

    private fun addPhoneField(value: String) {
        val field = layoutInflater.inflate(R.layout.item_phone_input, phonesContainer, false)
        val input = field.findViewById<TextInputEditText>(R.id.input_phone)
        // Every phone row has the same view ids, so Android's automatic state restore would
        // copy one number into all rows after a rotation. We save the phones ourselves
        // in onSaveInstanceState() instead.
        field.isSaveEnabled = false
        input.isSaveEnabled = false
        input.setText(value)
        // ✕ button: removes this phone field, or just clears it if it is the only one left
        (field as TextInputLayout).setEndIconOnClickListener {
            if (phonesContainer.childCount > 1) {
                phonesContainer.removeView(field)
            } else {
                input.text = null
                field.error = null
            }
        }
        phonesContainer.addView(field)
    }

    private fun addTagChip(tag: String, checked: Boolean) {
        val chip = layoutInflater.inflate(R.layout.chip_filter, tagGroup, false) as Chip
        chip.id = View.generateViewId()
        chip.isSaveEnabled = false // restored in restoreDynamicFields()
        chip.text = tag
        chip.isChecked = checked
        tagGroup.addView(chip)
    }

    /** Phone rows and tag chips are created in code, so we save and restore them ourselves. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (view == null) return
        val phones = phonesContainer.children
            .map { it.findViewById<TextInputEditText>(R.id.input_phone).text?.toString().orEmpty() }
            .toList()
        val chips = tagGroup.children.filterIsInstance<Chip>().toList()
        outState.putStringArrayList(STATE_PHONES, ArrayList(phones))
        outState.putStringArrayList(STATE_TAGS, ArrayList(chips.map { it.text.toString() }))
        outState.putBooleanArray(STATE_TAGS_CHECKED, chips.map { it.isChecked }.toBooleanArray())
    }

    private fun restoreDynamicFields(state: Bundle) {
        val phones = state.getStringArrayList(STATE_PHONES) ?: return
        val tags = state.getStringArrayList(STATE_TAGS) ?: return
        val checked = state.getBooleanArray(STATE_TAGS_CHECKED) ?: return

        phonesContainer.removeAllViews()
        if (phones.isEmpty()) addPhoneField("") else phones.forEach { addPhoneField(it) }

        tagGroup.removeAllViews()
        tags.forEachIndexed { index, tag -> addTagChip(tag, checked.getOrElse(index) { false }) }
    }

    private fun addNewTag() {
        val tag = newTagInput.text?.toString()?.trim().orEmpty()
        if (tag.isEmpty()) return
        val existing = tagGroup.children.filterIsInstance<Chip>()
            .firstOrNull { it.text.toString().equals(tag, ignoreCase = true) }
        if (existing != null) existing.isChecked = true else addTagChip(tag, checked = true)
        newTagInput.text = null
    }

    /**
     * Looks the address up with the Geocoder and replaces it with the full, formatted address.
     * The coordinates are kept in the ViewModel for Save. If the address is not found the
     * user can still save it as typed.
     */
    private fun formatAddress() {
        val typed = addressInput.text?.toString()?.trim().orEmpty()
        if (typed.isEmpty()) {
            addressLayout.error = getString(R.string.error_address_required)
            return
        }
        if (!formatButton.isEnabled) return // a lookup is already running
        addressLayout.error = null
        showFormatting(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val result = viewModel.formatAddress(typed)
            showFormatting(false)
            // The user changed the address while we were waiting: keep what they typed
            if (addressInput.text?.toString()?.trim() != typed) return@launch
            if (result != null) {
                addressInput.setText(result.formattedAddress)
                Toast.makeText(requireContext(), R.string.address_formatted, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), R.string.address_not_found, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showFormatting(formatting: Boolean) {
        formatButton.isEnabled = !formatting
        formatProgress.visibility = if (formatting) View.VISIBLE else View.INVISIBLE
    }

    private fun save() {
        // Ignore a second tap on Save that arrives after this screen has already closed
        // (it used to add the same restaurant twice).
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.addEditRestaurantFragment) return
        if (!saveButton.isEnabled) return // a save is already running

        val name = nameInput.text?.toString()?.trim().orEmpty()
        val address = addressInput.text?.toString()?.trim().orEmpty()
        var valid = true

        nameLayout.error = null
        addressLayout.error = null
        if (name.isEmpty()) {
            nameLayout.error = getString(R.string.error_name_required)
            valid = false
        }
        if (address.isEmpty()) {
            addressLayout.error = getString(R.string.error_address_required)
            valid = false
        }

        val phones = mutableListOf<String>()
        for (row in phonesContainer.children) {
            val layout = row.findViewById<TextInputLayout>(R.id.layout_phone)
            val phone = row.findViewById<TextInputEditText>(R.id.input_phone).text?.toString()?.trim().orEmpty()
            layout.error = null
            if (phone.isEmpty()) continue
            if (!Patterns.PHONE.matcher(phone).matches()) {
                layout.error = getString(R.string.error_phone_invalid)
                valid = false
            } else {
                phones.add(phone)
            }
        }

        if (!valid) return

        val tags = tagGroup.children.filterIsInstance<Chip>()
            .filter { it.isChecked }
            .map { it.text.toString() }
            .toList()

        saveButton.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = viewModel.save(
                name = name,
                address = address,
                phones = phones,
                description = descriptionInput.text?.toString()?.trim().orEmpty(),
                tags = tags,
                rating = ratingBar.rating
            )
            // The database write cannot be cancelled, so this code still runs if the screen
            // closed meanwhile (for example a rotation): then there is nothing left to update
            if (view == null) return@launch
            if (saved) {
                Toast.makeText(requireContext(), R.string.restaurant_saved, Toast.LENGTH_SHORT).show()
                if (navController.currentDestination?.id == R.id.addEditRestaurantFragment) {
                    navController.navigateUp()
                }
            } else {
                Toast.makeText(requireContext(), R.string.error_save_failed, Toast.LENGTH_LONG).show()
                saveButton.isEnabled = true
            }
        }
    }

    companion object {
        private const val STATE_PHONES = "phones"
        private const val STATE_TAGS = "tags"
        private const val STATE_TAGS_CHECKED = "tagsChecked"
    }
}
