using UnityEngine;
using UnityEngine.Events;
using UnityEngine.InputSystem;

public class ShipTravel : MonoBehaviour
{
    public enum State { Free, Aligning, Warping }

    [Header("Start")]
    public Transform startBody;            // drag Earth here
    public Transform startFaceTarget;      // drag Mars here
    public float startAltitude = 0.5f;  

    [Header("Warp")]
    public SpacecraftMove manualControl;   // the SpacecraftMove on this same object
    public float warpUnitsPerSecond = 150f;
    public float minWarpTime = 4f;
    public float maxWarpTime = 10f;
    public float alignTurnSpeed = 45f;     // degrees per second while lining up
    public float alignTolerance = 3f;      // degrees

    [Header("Testing without VR: keys 1-9 pick, Enter engages")]
    public Destination[] quickList;

    [Header("Events (for effects and title cards later)")]
    public UnityEvent onWarpStart;
    public UnityEvent onArrived;

    public State state = State.Free;
    public Destination destination { get; private set; }

    Transform anchor;       // the body the ship rides along with
    Vector3 anchorLast;
    Vector3 warpStart, approachDir;
    float warpDuration, warpTime;
    float alignTime;

    void Start()
    {
        if (startBody == null || startFaceTarget == null)
        {
            Debug.LogError("ShipTravel: assign startBody (Earth) and startFaceTarget (Mars) in the Inspector.");
            return;
        }

        Vector3 earthCenter = startBody.position;
        float earthRadius = GetVisualRadius(startBody);

        Vector3 toMars = (startFaceTarget.position - earthCenter).normalized;
        Vector3 side = Vector3.Cross(Vector3.up, toMars).normalized;
        Vector3 offset = (side + Vector3.up * 0.3f).normalized * (earthRadius + startAltitude);

        transform.position = earthCenter + offset;
        Vector3 toMarsFromShip = startFaceTarget.position - transform.position;
        transform.rotation = Quaternion.LookRotation(toMarsFromShip, Vector3.up);
        SetAnchor(startBody);

        Debug.Log("ShipTravel: spawned near " + startBody.name + ", facing " + startFaceTarget.name);
        Debug.Log("SPAWN DEBUG: earthCenter=" + earthCenter +
                " earthRadius=" + earthRadius +
                " offset=" + offset +
                " shipPos=" + transform.position +
                " marsPos=" + startFaceTarget.position);
    }
    static float GetVisualRadius(Transform t)
    {
        Renderer r = t.GetComponentInChildren<Renderer>();
        return r != null ? r.bounds.extents.x : 1f;
    }

    public void SetDestination(Destination d)
    {
        if (state != State.Free) return;
        destination = d;
        Debug.Log("Destination: " + d.displayName);
    }

    public void EngageWarp()
    {
        alignTime = 0f;
        Debug.Log("EngageWarp called. state=" + state + ", destination=" + (destination != null ? destination.displayName : "none"));
        if (state != State.Free || destination == null) return;
        state = State.Aligning;
        if (manualControl != null) manualControl.enabled = false;
    }

    void SetAnchor(Transform t)
    {
        anchor = t;
        anchorLast = t.position;
    }

    void FollowAnchor()
    {
        if (anchor == null) return;
        transform.position += anchor.position - anchorLast;
        anchorLast = anchor.position;
    }

    void Update()
    {
        Keyboard kb = Keyboard.current;
        if (kb == null) return;

        for (int i = 0; i < quickList.Length && i < 9; i++)
            if (kb[(Key)((int)Key.Digit1 + i)].wasPressedThisFrame) SetDestination(quickList[i]);

        if (kb.enterKey.wasPressedThisFrame) EngageWarp();
        if (kb.backspaceKey.wasPressedThisFrame) CancelWarp();
    }

    // LateUpdate runs after the planets have moved this frame
    void LateUpdate()
    {
        if (state == State.Free) FollowAnchor();
        else if (state == State.Aligning) Align();
        else Warp();
    }

    void Align()
    {
        alignTime += Time.deltaTime;
        if (alignTime > 3f) { StartWarp(); return; }
        FollowAnchor();
        Vector3 toTarget = destination.transform.position - transform.position;
        if (toTarget.sqrMagnitude < 0.0001f) { StartWarp(); return; }

        Quaternion goal = Quaternion.LookRotation(toTarget);
        transform.rotation = Quaternion.RotateTowards(transform.rotation, goal, alignTurnSpeed * Time.deltaTime);
        if (Quaternion.Angle(transform.rotation, goal) < alignTolerance) StartWarp();
    }

    void StartWarp()
    {
        Debug.Log("StartWarp: distance to destination = " + Vector3.Distance(transform.position, destination.transform.position));
        anchor = null;
        warpStart = transform.position;
        approachDir = (warpStart - destination.transform.position).normalized;
        float distance = Vector3.Distance(warpStart, destination.transform.position) - destination.stopDistance;
        warpDuration = Mathf.Clamp(distance / warpUnitsPerSecond, minWarpTime, maxWarpTime);
        warpTime = 0f;
        state = State.Warping;
        onWarpStart.Invoke();
    }

    void Warp() 
    {
        warpTime += Time.deltaTime;
        float t = Mathf.Clamp01(warpTime / warpDuration);
        float eased = Mathf.SmoothStep(0f, 1f, t);

        // the end point follows the moving body, so we arrive exactly at it
        Vector3 end = destination.transform.position + approachDir * destination.stopDistance;
        transform.position = Vector3.Lerp(warpStart, end, eased);

        Vector3 look = destination.transform.position - transform.position;
        if (look.sqrMagnitude > 0.0001f)
        {
            Quaternion goal = Quaternion.LookRotation(look);
            transform.rotation = Quaternion.RotateTowards(transform.rotation, goal, 90f * Time.deltaTime);
        }

        if (t >= 1f) Arrive();
    }

    void Arrive()
    {
        state = State.Free;   // leave the warp state so Warp() stops running
        Debug.Log("Arrived at " + destination.displayName);
        SetAnchor(destination.transform);
        if (manualControl != null) manualControl.enabled = true;
        onArrived.Invoke();
        Debug.Log("Distance to " + destination.displayName + " center: " + Vector3.Distance(transform.position, destination.transform.position));
    }

    public void CancelWarp()
        {
            state = State.Free;
            if (manualControl != null) manualControl.enabled = true;
        }
}