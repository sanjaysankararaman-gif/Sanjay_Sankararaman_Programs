# Solar System (VR)

An interactive, immersive Solar System built in Unity for VR. The user flies a spacecraft through a scaled, animated model of the Solar System, from Earth to the Milky Way, and can look closely at the planets, moons and other objects. The walkthrough is designed as an educational experience for children. **Status: in progress.**

## Play It Online

**[Orbit – Solar System Walkthrough](https://play.unity.com/en/games/16d97166-ce28-4bb4-97eb-2d2b417a39d9/orbit-walkthrough)**

A fully interactive version of the Solar System that runs in a browser or on a phone, with no download needed. It is a test version built with Unity Spark, Unity's AI-assisted tool, so it is not VR compatible. The VR version in this folder is the one built by hand in Unity.

## Features

**Solar system**
- The Sun and eight planets, each sized to its true ratio relative to Earth, orbiting with tilts, spins and orbit speeds
- Three dwarf planets: Ceres, Pluto and Eris
- Eleven moons: the Moon, Phobos, Deimos, Io, Europa, Ganymede, Callisto, Titan, Titania, Oberon and Triton. Triton orbits backwards
- Saturn with a generated ring mesh
- Two asteroid belts: the Main Belt and the Kuiper Belt
- Four comets on elliptical orbits, with tails that point away from the Sun
- Orbit trails showing each body's path

**Milky Way**
- A procedurally generated particle spiral with a bulge, a disc and two arms
- A galaxy image shown on a flat plane with additive blending

**Spacecraft and travel**
- A cockpit model with a camera in the pilot's seat
- Thumbstick and keyboard flight, with a collision guard that stops the ship before it reaches a body and glides it to a safe position
- Light-speed warp to any selected body, held in warp until a full-screen light-speed video has finished

**Guidance**
- Title cards with facts about each stop, shown on arrival and toggled by a button or key
- A guided tour from Earth to the Milky Way, with Next and Previous controls that the user can use at any time

**Platform**
- Starfield skybox
- VR support through the XR Interaction Toolkit and OpenXR, with an XR Device Simulator for testing without a headset

## Tech Used

- **Unity 6** with the Universal Render Pipeline (URP)
- **C#** for orbits, trails, belts, rings, the galaxy, the spacecraft, travel, the guard, title cards and the tour
- **Input System** for keyboard and controller input
- **XR Interaction Toolkit** and **OpenXR** for VR
- **TextMeshPro** for title card text
- **Video Player** for the warp video
- **glTFast** for importing GLB models of Saturn and several moons
- Texture maps from Solar System Scope, and 3D models from NASA's 3D resources

## Project Structure

- `Assets/Scripts`: all gameplay, orbit, travel, title card and tour scripts
- `Assets/Scenes/SolarSystem.unity`: the main scene
- `Assets/Textures`: planet, Sun and starfield textures
- `Assets/Moons_glb`: GLB models of Saturn and several moons

## Credits

Textures are from Solar System Scope. Models are from NASA's 3D resources. The cockpit model is a free low-poly model from CGTrader. Licences for all third-party assets should be checked and credited before the project is shared publicly.

## What I'm Working On Next

- Testing the full walkthrough on a Meta Quest headset, once the headset is authorised for development
- Adding controller interaction for the warp lever, the planets and the dashboard buttons
- Reducing the asteroid mesh detail for better performance on the headset
- Adding sound for the warp and arrival
- Adding title card fonts and layout polish