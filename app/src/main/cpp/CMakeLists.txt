cmake_minimum_required(VERSION 3.22.1)
project(vaultnative CXX)

include(FetchContent)

if(EXISTS "${CMAKE_SOURCE_DIR}/sodium/${ANDROID_ABI}/lib/libsodium.a" AND EXISTS "${CMAKE_SOURCE_DIR}/sodium/${ANDROID_ABI}/include")
    add_library(sodium STATIC IMPORTED)
    set_target_properties(sodium PROPERTIES
            IMPORTED_LOCATION ${CMAKE_SOURCE_DIR}/sodium/${ANDROID_ABI}/lib/libsodium.a
            INTERFACE_INCLUDE_DIRECTORIES ${CMAKE_SOURCE_DIR}/sodium/${ANDROID_ABI}/include)
else()
    set(SODIUM_DISABLE_TESTS ON CACHE BOOL "" FORCE)
    FetchContent_Declare(
        sodium
        GIT_REPOSITORY https://github.com/robinlinden/libsodium-cmake.git
        GIT_TAG master
        GIT_SUBMODULES_RECURSE TRUE
    )
    FetchContent_MakeAvailable(sodium)
endif()
add_library(vaultnative SHARED argon2_jni.cpp securekey.cpp)
target_link_libraries(vaultnative sodium)



