'use client';

import { useEffect, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import { api, ApiError, type Profile, type SocialLink } from '@/lib/api';
import { Alert, Button, Card, CardHeader, Field, Spinner, TextArea, TextInput } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

const BLANK: Profile = {
  fullName: '',
  headline: '',
  bio: '',
  avatarUrl: '',
  location: '',
  email: '',
  phone: '',
  availableForHire: true,
  currentFocus: '',
  resumeUrl: '',
  socialLinks: [],
};

export default function ProfilePage() {
  const [profile, setProfile] = useState<Profile>(BLANK);
  const [links, setLinks] = useState<SocialLink[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    (async () => {
      try {
        const loaded = await api<Profile>('/api/v1/me/profile');
        setProfile({ ...BLANK, ...loaded });
        setLinks(loaded.socialLinks ?? []);
      } catch (e) {
        setError(e instanceof ApiError ? e.message : 'Could not load your profile.');
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  const update = (key: keyof Profile) => (event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
    setProfile((current) => ({ ...current, [key]: event.target.value }));

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    setSaved(false);
    try {
      const savedProfile = await api<Profile>('/api/v1/me/profile', {
        method: 'PUT',
        body: JSON.stringify({
          fullName: profile.fullName,
          headline: profile.headline,
          bio: profile.bio,
          avatarUrl: profile.avatarUrl || null,
          location: profile.location || null,
          email: profile.email || null,
          phone: profile.phone || null,
          availableForHire: profile.availableForHire,
          currentFocus: profile.currentFocus || null,
          resumeUrl: profile.resumeUrl || null,
        }),
      });
      const savedLinks = await api<SocialLink[]>('/api/v1/me/profile/social-links', {
        method: 'PUT',
        body: JSON.stringify(
          links
            .filter((link) => link.platform.trim() && link.url.trim())
            .map((link, index) => ({
              platform: link.platform.trim(),
              url: link.url.trim(),
              handle: link.handle || null,
              iconKey: link.iconKey || null,
              displayOrder: index,
              visible: link.visible !== false,
            })),
        ),
      });
      setProfile({ ...savedProfile, socialLinks: savedLinks });
      setLinks(savedLinks);
      setSaved(true);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not save your profile.');
    } finally {
      setSaving(false);
    }
  };

  const updateLink = (index: number, key: keyof SocialLink, value: string) =>
    setLinks((current) => current.map((link, i) => (i === index ? { ...link, [key]: value } : link)));

  if (loading) return <Spinner label="Loading your profile" />;

  return (
    <>
      <PageHead title="Profile" lede="The first thing a visitor reads. Keep the headline concrete and the biography short." />

      <form className="stack" onSubmit={submit}>
        {error ? <Alert>{error}</Alert> : null}
        {saved ? <Alert tone="success">Profile saved.</Alert> : null}

        <Card>
          <CardHeader title="Identity" subtitle="Name, headline and biography." />
          <div className="card-body grid-2">
            <Field label="Full name" wide>
              <TextInput value={profile.fullName} onChange={update('fullName')} required />
            </Field>
            <Field label="Professional headline" wide hint="One line: what you do and for whom.">
              <TextInput value={profile.headline} onChange={update('headline')} required />
            </Field>
            <Field label="Biography" wide hint="Two or three sentences beat a wall of text.">
              <TextArea value={profile.bio} onChange={update('bio')} required />
            </Field>
            <Field label="Location">
              <TextInput value={profile.location ?? ''} onChange={update('location')} />
            </Field>
            <Field label="Current focus">
              <TextInput value={profile.currentFocus ?? ''} onChange={update('currentFocus')} />
            </Field>
            <Field label="Profile photo URL">
              <TextInput value={profile.avatarUrl ?? ''} onChange={update('avatarUrl')} placeholder="https://" />
            </Field>
            <Field label="Resume URL">
              <TextInput value={profile.resumeUrl ?? ''} onChange={update('resumeUrl')} placeholder="https://" />
            </Field>
            <Field label="Contact email" hint="Shown on your portfolio only if you fill it in.">
              <TextInput type="email" value={profile.email ?? ''} onChange={update('email')} />
            </Field>
            <Field label="Phone">
              <TextInput value={profile.phone ?? ''} onChange={update('phone')} />
            </Field>
            <Field label="Availability" wide>
              <label className="checkbox">
                <input
                  type="checkbox"
                  checked={profile.availableForHire}
                  onChange={(e) => setProfile((current) => ({ ...current, availableForHire: e.target.checked }))}
                />
                Open to opportunities
              </label>
            </Field>
          </div>
        </Card>

        <Card>
          <CardHeader
            title="Social links"
            subtitle="Saved together with the profile. Order is the order shown."
            action={
              <Button
                type="button"
                variant="ghost"
                onClick={() => setLinks((current) => [...current, { platform: '', url: '', handle: '', visible: true }])}
              >
                <Plus size={15} aria-hidden /> Add link
              </Button>
            }
          />
          <div className="card-body stack">
            {links.length === 0 ? (
              <p style={{ color: 'rgb(var(--fg-3))', fontSize: '0.875rem' }}>
                No links yet. GitHub, LinkedIn and a personal site are a good start.
              </p>
            ) : null}
            {links.map((link, index) => (
              <div key={`${link.id ?? 'new'}-${index}`} className="grid-2" style={{ alignItems: 'end' }}>
                <Field label="Platform">
                  <TextInput
                    value={link.platform}
                    onChange={(e) => updateLink(index, 'platform', e.target.value)}
                    placeholder="GitHub"
                  />
                </Field>
                <Field label="URL">
                  <TextInput
                    value={link.url}
                    onChange={(e) => updateLink(index, 'url', e.target.value)}
                    placeholder="https://github.com/you"
                  />
                </Field>
                <Field label="Handle">
                  <TextInput
                    value={link.handle ?? ''}
                    onChange={(e) => updateLink(index, 'handle', e.target.value)}
                    placeholder="@you"
                  />
                </Field>
                <div className="row">
                  <label className="checkbox">
                    <input
                      type="checkbox"
                      checked={link.visible !== false}
                      onChange={(e) =>
                        setLinks((current) =>
                          current.map((item, i) => (i === index ? { ...item, visible: e.target.checked } : item)),
                        )
                      }
                    />
                    Visible
                  </label>
                  <Button
                    type="button"
                    variant="danger"
                    onClick={() => setLinks((current) => current.filter((_, i) => i !== index))}
                  >
                    <Trash2 size={15} aria-hidden /> Remove
                  </Button>
                </div>
              </div>
            ))}
          </div>
        </Card>

        <div className="row">
          <Button type="submit" loading={saving}>
            Save profile
          </Button>
        </div>
      </form>
    </>
  );
}
