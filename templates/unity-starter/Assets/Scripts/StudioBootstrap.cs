using UnityEngine;

public class StudioBootstrap : MonoBehaviour
{
    private void Awake()
    {
        if (FindObjectOfType<StudioModMenu>() == null)
            gameObject.AddComponent<StudioModMenu>();
    }
}
