package com.yourbrand.fitness

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.yourbrand.fitness.databinding.ActivityMainBinding
import com.yourbrand.fitness.ui.home.HomeFragment
import com.yourbrand.fitness.ui.programs.ProgramListFragment
import com.yourbrand.fitness.ui.calories.CaloriesFragment
import com.yourbrand.fitness.ui.progress.ProgressFragment
import com.yourbrand.fitness.ui.profile.ProfileFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Start with home fragment
        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
            binding.bottomNav.setCheckedItemId(R.id.home)
        }

        // Bottom navigation setup
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.home -> replaceFragment(HomeFragment())
                R.id.programs -> replaceFragment(ProgramListFragment())
                R.id.calories -> replaceFragment(CaloriesFragment())
                R.id.progress -> replaceFragment(ProgressFragment())
                R.id.profile -> replaceFragment(ProfileFragment())
            }
            true
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.frame_container, fragment)
            .commit()
    }
}