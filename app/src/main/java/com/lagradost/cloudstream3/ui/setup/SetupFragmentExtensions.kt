package com.lagradost.cloudstream3.ui.setup

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.lifecycleScope
import androidx.appcompat.app.AlertDialog
import android.widget.Toast
import com.lagradost.cloudstream3.ui.settings.Globals.PHONE
import com.lagradost.cloudstream3.ui.settings.Globals.isLayout
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lagradost.cloudstream3.APIHolder.apis
import com.lagradost.cloudstream3.MainActivity.Companion.afterRepositoryLoadedEvent
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.databinding.FragmentSetupExtensionsBinding
import com.lagradost.cloudstream3.mvvm.safe
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.plugins.RepositoryManager.PREBUILT_REPOSITORIES
import com.lagradost.cloudstream3.ui.BaseFragment
import com.lagradost.cloudstream3.ui.settings.extensions.PluginsViewModel
import com.lagradost.cloudstream3.ui.settings.extensions.RepoAdapter
import com.lagradost.cloudstream3.utils.Coroutines.main
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding

class SetupFragmentExtensions : BaseFragment<FragmentSetupExtensionsBinding>(
    BaseFragment.BindingCreator.Inflate(FragmentSetupExtensionsBinding::inflate)
) {
    companion object {
        const val SETUP_EXTENSION_BUNDLE_IS_SETUP = "isSetup"
        private const val CNC_REPO = "https://raw.githubusercontent.com/NivinCNC/CNCVerse-Cloud-Stream-Extension/refs/heads/builds/CNC.json"

        /**
         * If false then this is treated a singular screen with a done button
         * */
        fun newInstance(isSetup: Boolean): Bundle {
            return Bundle().apply {
                putBoolean(SETUP_EXTENSION_BUNDLE_IS_SETUP, isSetup)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        afterRepositoryLoadedEvent += ::setRepositories
    }

    override fun onStop() {
        super.onStop()
        afterRepositoryLoadedEvent -= ::setRepositories
    }

    override fun fixLayout(view: View) {
        fixSystemBarsPadding(view)
    }

    private fun suggestions(): List<String> {
        val ctx = context ?: return listOf(CNC_REPO)
        return (listOf(CNC_REPO) +
            com.lagradost.cloudstream3.cineflix.CineFlixOnlineControls.recommendedRepositories(ctx)).distinct()
    }

    private fun setRepositories(success: Boolean = true) {
        main {
            val repositories = RepositoryManager.getRepositories() + PREBUILT_REPOSITORIES
            val hasRepos = repositories.isNotEmpty()
            binding?.repoRecyclerView?.isVisible = hasRepos
            binding?.blankRepoScreen?.isVisible = !hasRepos
            binding?.cineflixAddRepository?.isVisible = isLayout(PHONE) && suggestions().any { url -> repositories.none { it.url == url } }
            binding?.cineflixAddRepository?.setText(R.string.cineflix_recommended_repositories)

            if (hasRepos) {
                binding?.repoRecyclerView?.adapter = RepoAdapter(true, {}, {
                    PluginsViewModel.downloadAll(activity, it, null)
                }).apply { submitList(repositories.toList()) }
            }
//            else {
//                list_repositories?.setOnClickListener {
//                    // Open webview on tv if browser fails
//                    openBrowser(PUBLIC_REPOSITORIES_LIST, isTvSettings(), this)
//                }
//            }
        }
    }

    override fun onBindingCreated(binding: FragmentSetupExtensionsBinding) {
        val isSetup = arguments?.getBoolean(SETUP_EXTENSION_BUNDLE_IS_SETUP) ?: false

        safe {
            setRepositories()
            binding.apply {
                if (!isSetup) {
                    nextBtt.setText(R.string.setup_done)
                }
                prevBtt.isVisible = isSetup
                cineflixAddRepository.setOnClickListener {
                    val ctx = context ?: return@setOnClickListener
                    val installed = RepositoryManager.getRepositories() + PREBUILT_REPOSITORIES
                    val urls = suggestions().filter { url -> installed.none { it.url == url } }
                    if (urls.isEmpty()) return@setOnClickListener
                    AlertDialog.Builder(ctx)
                        .setTitle(R.string.cineflix_recommended_repositories)
                        .setItems(urls.toTypedArray()) { _, index ->
                            val selectedUrl = urls[index]
                            AlertDialog.Builder(ctx)
                        .setTitle(R.string.cineflix_recommended_repositories)
                        .setMessage(getString(R.string.cineflix_repository_safety) + "\n\n" + selectedUrl)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok) { _, _ ->
                            cineflixAddRepository.isEnabled = false
                            viewLifecycleOwner.lifecycleScope.launch {
                                try {
                                    val added = withContext(Dispatchers.IO) {
                                        val repo = RepositoryManager.parseRepository(selectedUrl) ?: return@withContext false
                                        RepositoryManager.addRepository(RepositoryData(repo.iconUrl, repo.name, selectedUrl, repo.description))
                                        true
                                    }
                                    if (added) setRepositories()
                                    else Toast.makeText(ctx, R.string.cineflix_repo_load_failed, Toast.LENGTH_LONG).show()
                                } finally {
                                    this@SetupFragmentExtensions.binding?.cineflixAddRepository?.isEnabled = true
                                }
                            }
                        }.show()
                        }.setNegativeButton(R.string.cancel, null).show()
                }

                nextBtt.setOnClickListener {
                    // Continue setup
                    if (isSetup)
                        if (
                        // If any available languages
                            apis.distinctBy { it.lang }.size > 1
                        ) {
                            findNavController().navigate(R.id.action_navigation_setup_extensions_to_navigation_setup_provider_languages)
                        } else {
                            findNavController().navigate(R.id.action_navigation_setup_extensions_to_navigation_setup_media)
                        }
                    else
                        findNavController().navigate(R.id.navigation_home)
                }

                prevBtt.setOnClickListener {
                    findNavController().navigate(R.id.navigation_setup_language)
                }
            }
        }
    }
}
