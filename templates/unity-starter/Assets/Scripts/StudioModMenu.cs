using UnityEngine;

/// <summary>Touch-friendly settings overlay for a game project you own.</summary>
public class StudioModMenu : MonoBehaviour
{
    [SerializeField] private bool startOpen = false;
    private bool open;
    private bool showFps = true;
    private float masterVolume = 0.8f;
    private float sensitivity = 1.0f;
    private float smoothedDelta;
    private Rect windowRect;

    public float Sensitivity => sensitivity;

    private void Awake()
    {
        open = startOpen;
        windowRect = new Rect(18, 72, Mathf.Min(330, Screen.width - 36), 320);
    }

    private void Update()
    {
        smoothedDelta = Mathf.Lerp(smoothedDelta, Time.unscaledDeltaTime, 0.1f);
    }

    private void OnGUI()
    {
        if (GUI.Button(new Rect(16, 16, 136, 44), "STUDIO MENU")) open = !open;
        if (open) windowRect = GUI.Window(7519, windowRect, DrawSettings, "Game Settings");
    }

    private void DrawSettings(int windowId)
    {
        GUILayout.Space(8);
        GUILayout.Label("Master volume: " + masterVolume.ToString("0.00"));
        masterVolume = GUILayout.HorizontalSlider(masterVolume, 0f, 1f);
        AudioListener.volume = masterVolume;
        GUILayout.Space(10);
        GUILayout.Label("Sensitivity: " + sensitivity.ToString("0.00"));
        sensitivity = GUILayout.HorizontalSlider(sensitivity, 0.2f, 3f);
        GUILayout.Space(10);
        showFps = GUILayout.Toggle(showFps, "Show FPS");
        if (showFps && smoothedDelta > 0f)
            GUILayout.Label("FPS: " + (1f / smoothedDelta).ToString("0"));
        GUILayout.Space(8);
        if (GUILayout.Button("Close")) open = false;
        GUI.DragWindow(new Rect(0, 0, 10000, 28));
    }
}
