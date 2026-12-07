using System.Collections.Generic;
using UnityEngine;
using UnityEngine.InputSystem;

public class TourDirector : MonoBehaviour
{
    [Header("Links")]
    public ShipTravel travel;                                   // the ShipTravel on SpaceShip
    public SpacecraftMove manual;                               // the SpacecraftMove on SpaceShip
    public List<Destination> stops = new List<Destination>();   // Earth first, Galaxy last

    [Header("Testing keys (replace with dashboard buttons later)")]
    public Key nextKey = Key.Equals;
    public Key previousKey = Key.Minus;

    // Headset buttons: right A = next stop, left X = previous stop
    InputAction nextButton = new InputAction("Next", binding: "<XRController>{RightHand}/{PrimaryButton}");
    InputAction prevButton = new InputAction("Prev", binding: "<XRController>{LeftHand}/{PrimaryButton}");

    public int CurrentStop { get; private set; }                // index in the list; starts at Earth
    public bool TourActive { get; private set; } = true;        // false once the user flies manually

    void OnEnable()
    {
        nextButton.Enable();
        prevButton.Enable();
    }

    void OnDisable()
    {
        nextButton.Disable();
        prevButton.Disable();
    }

    void Start()
    {
        CurrentStop = 0;
        if (stops.Count > 0) travel.SetDestination(stops[0]);   // so the title card can show Earth
        travel.onArrived.AddListener(OnArrived);
    }

    void OnDestroy()
    {
        travel.onArrived.RemoveListener(OnArrived);
    }

    void Update()
    {
        // Joystick or arrow-key flying takes the ship off the tour
        if (manual != null && manual.IsFlying) TourActive = false;

        // Keyboard, for testing on the desktop
        Keyboard kb = Keyboard.current;
        if (kb != null)
        {
            if (kb[nextKey].wasPressedThisFrame) Next();
            if (kb[previousKey].wasPressedThisFrame) Previous();
        }

        // Headset buttons
        if (nextButton.WasPressedThisFrame()) Next();
        if (prevButton.WasPressedThisFrame()) Previous();
    }

    // Also called by dashboard buttons in the headset later
    public void Next()
    {
        if (CurrentStop >= stops.Count - 1) return;     // already at the Galaxy
        GoTo(CurrentStop + 1);
    }

    public void Previous()
    {
        if (CurrentStop <= 0) return;                   // already at Earth
        GoTo(CurrentStop - 1);
    }

    void GoTo(int index)
    {
        if (travel.state != ShipTravel.State.Free) return;   // a warp is already running

        CurrentStop = index;
        TourActive = true;
        travel.SetDestination(stops[index]);
        travel.EngageWarp();
    }

    // Every time the ship finishes a warp, keep the tour position in step with where it stopped
    void OnArrived()
    {
        int index = stops.IndexOf(travel.destination);
        if (index >= 0) CurrentStop = index;
    }
}