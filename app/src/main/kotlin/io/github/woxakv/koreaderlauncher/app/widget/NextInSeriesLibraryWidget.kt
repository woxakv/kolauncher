package io.github.woxakv.koreaderlauncher.app.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.woxakv.koreaderlauncher.domain.library.GetNextInSeriesUseCase
import javax.inject.Inject

/** The placed Next in series widgets. */
class NextInSeriesLibraryWidget @Inject constructor(
    @ApplicationContext context: Context,
    getNextInSeries: GetNextInSeriesUseCase,
) : PlacedLibraryWidget(context, NextInSeriesWidgetReceiver::class.java, { NextInSeriesGlanceWidget(getNextInSeries) })
