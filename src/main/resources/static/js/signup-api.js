export async function post(path, data) {
    const tokenResponse = await fetch("/api/users/csrf", {
        headers: { Accept: "application/json" },
        cache: "no-store",
    });

    if (!tokenResponse.ok || tokenResponse.redirected) {
        throw new Error("Could not get a registration token. Reload the page and try again.");
    }

    const { headerName, token } = await tokenResponse.json();

    return fetch(path, {
        method: "POST",
        headers: {
            Accept: "application/json",
            "Content-Type": "application/json",
            [headerName]: token,
        },
        body: JSON.stringify(data),
    });
}
