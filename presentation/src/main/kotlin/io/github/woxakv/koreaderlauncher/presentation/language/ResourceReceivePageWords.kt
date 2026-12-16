package io.github.woxakv.koreaderlauncher.presentation.language

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.woxakv.koreaderlauncher.domain.receive.ReceivePageWords
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveResult
import io.github.woxakv.koreaderlauncher.presentation.R
import javax.inject.Inject

/** Read from resources each time, so the page follows the App language. */
class ResourceReceivePageWords @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReceivePageWords {
    override fun formTitle(): String = context.getString(R.string.page_send_a_book)

    override fun formExplanation(): String = context.getString(R.string.page_choose_files)

    override fun send(): String = context.getString(R.string.page_send)

    override fun sendMore(): String = context.getString(R.string.page_send_more)

    override fun notFound() = context.getString(R.string.page_not_found) to context.getString(R.string.page_wrong_address)

    override fun notAllowed() = context.getString(R.string.page_not_allowed) to context.getString(R.string.page_use_the_page)

    override fun tooLarge() = context.getString(R.string.page_too_large) to context.getString(R.string.page_file_too_large)

    override fun couldNotSendTitle(): String = context.getString(R.string.page_could_not_send)

    override fun notUnderstood(): String = context.getString(R.string.page_not_understood)

    override fun noFileChosen(): String = context.getString(R.string.page_no_file)

    override fun sentTitle(): String = context.getString(R.string.page_sent)

    override fun notSavedTitle(): String = context.getString(R.string.page_not_saved)

    override fun outcome(offered: String, result: ReceiveResult): String = when (result) {
        is ReceiveResult.Saved -> context.getString(R.string.page_saved_as, result.name)
        ReceiveResult.NotABook -> context.getString(R.string.page_not_a_book, offered)
        ReceiveResult.NoBooksFolder, ReceiveResult.NeedsWriteAccess -> context.getString(R.string.page_no_folder, offered)
        ReceiveResult.Failed -> context.getString(R.string.page_failed, offered)
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface ReceivePageWordsModule {
    @Binds
    fun receivePageWords(words: ResourceReceivePageWords): ReceivePageWords
}
