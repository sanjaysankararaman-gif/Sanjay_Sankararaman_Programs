using System.Collections;
using UnityEngine;

public class WarpEffect : MonoBehaviour
{
    public ShipTravel travel;               // the ShipTravel on this object
    public ParticleSystem streaks;          // WarpStreaks, child of the Main Camera
    public Renderer flashQuad;              // optional: flash quad, child of the Main Camera
    public float streakRate = 300f;         // streaks per second while warping
    public float flashTime = 0.6f;          // how long a flash takes to fade

    ShipTravel.State lastState;
    ParticleSystem.EmissionModule emission;
    Coroutine flashRoutine;

    void Start()
    {
        lastState = travel.state;
        emission = streaks.emission;
        emission.rateOverTime = 0f;
        streaks.Play();

        if (flashQuad != null) SetFlashAlpha(0f);
    }

    void Update()
    {
        // Watch the travel state, so this works without any event wiring
        ShipTravel.State now = travel.state;
        if (now == lastState) return;

        if (now == ShipTravel.State.Warping) StartWarpVisuals();
        else if (lastState == ShipTravel.State.Warping) EndWarpVisuals();

        lastState = now;
    }

    void StartWarpVisuals()
    {
        emission.rateOverTime = streakRate;
        Flash(0.4f);
    }

    void EndWarpVisuals()
    {
        // Stop new streaks. Existing ones fade out over their lifetime.
        emission.rateOverTime = 0f;
        Flash(0.8f);
    }

    void Flash(float strength)
    {
        if (flashQuad == null) return;
        if (flashRoutine != null) StopCoroutine(flashRoutine);
        flashRoutine = StartCoroutine(FlashRoutine(strength));
    }

    IEnumerator FlashRoutine(float strength)
    {
        float t = 0f;
        while (t < flashTime)
        {
            t += Time.deltaTime;
            float alpha = Mathf.Lerp(strength, 0f, t / flashTime);   // fade from strength to 0
            SetFlashAlpha(alpha);
            yield return null;
        }
        SetFlashAlpha(0f);
        flashRoutine = null;
    }

    void SetFlashAlpha(float alpha)
    {
        Material m = flashQuad.material;
        Color c = m.GetColor("_BaseColor");
        c.a = alpha;
        m.SetColor("_BaseColor", c);
    }
}